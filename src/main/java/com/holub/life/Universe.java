package com.holub.life;

import java.io.*;

import java.awt.*;
import javax.swing.*;
import java.awt.event.*;
import java.util.Set;

import com.holub.io.Files;
import com.holub.ui.MenuSite;

import com.holub.life.Cell;
import com.holub.life.Storable;
import com.holub.life.Clock;
import com.holub.life.Neighborhood;
import com.holub.life.Resident;

/**
 * The Universe is a mediator that sits between the Swing
 * event model and the Life classes. It is also a singleton,
 * accessed via Universe.instance(). It handles all
 * Swing events and translates them into requests to the
 * outermost Neighborhood. It also creates the Composite
 * Neighborhood.
 *
 * @include /etc/license.txt
 */

public class Universe extends JPanel
{	private 		final Cell  	outermostCell;
	private 		final RuleHolder ruleHolder = new RuleHolder();

	// 판과 규칙을 바꾸거나 읽는 곳은 모두 이 잠금을 잡는다 (ADR 005).
	// 세대 진행은 Clock의 스레드에서, 클릭과 메뉴는 Swing의 스레드에서 실행되기 때문이다.
	private final Object boardLock = new Object();
	private final BoardEditor editor;
	private CellStroke stroke; // Swing event thread only. The board changes on release.
	private final JButton undoButton = new JButton("Undo edit");
	private final CardLayout editModes = new CardLayout();
	private final JPanel editOptions = new JPanel(editModes);
	private final RuleSelector leftRule;
	private final PopulationHistory history = new PopulationHistory();
	private final PopulationChart chart = new PopulationChart(history);
	private final RuleComparison comparison;
	private final RuleComparisonPanel comparisonPanel;
	private boolean comparisonEnabled; // Read and written under boardLock.
	private PredictionRequest mainState; // Latest board read under boardLock.
	private Set<Point> differences = Set.of(); // Painted on the Swing event thread.
	private long generationNumber = 0;	// 지금 몇 세대째인가. boardLock을 잡고 쓴다
	private long changeNumber = 0;		// 클릭, Clear, Load, 규칙 변경 때 올린다. boardLock을 잡고 쓴다

	/** 결말을 예측할 때 최대 몇 세대까지 미리 돌려 볼지. */
	private static final int PREDICTION_LIMIT = 500;

	private final EndingPredictor predictor = new EndingPredictor(PREDICTION_LIMIT);

	private final StatusLine statusLine  = new StatusLine();	// 창 아래 두 줄의 글자를 만든다. Swing의 스레드에서만 쓴다
	private final JLabel	 stateLabel  = new FixedLabel();	// 윗줄: 세대 수, 세포 수, 규칙
	private final JLabel	 endingLabel = new FixedLabel();	// 아랫줄: 예측한 결말
	private final JPanel	 statusBar	 = new JPanel( new GridLayout(2,1) );	// 두 줄을 담는다. Life가 창에 붙인다

	/** 결말을 보여 주는 아랫줄의 글자 크기. */
	private static final float ENDING_FONT_SIZE = 16f;

	/**
	 * 글자가 바뀌어도 창의 배치를 다시 하라고 요청하지 않는 글자 칸.
	 * 이 글자 칸의 높이는 한 줄로 정해져 있다. 세대 번호나 세포 수가 바뀔 때마다 판을 다시 배치할 필요가 없다.
	 */
	private static class FixedLabel extends JLabel
	{	FixedLabel()
		{	super(" ");
		}
		public void revalidate()
		{	// 일부러 아무것도 하지 않는다
		}
	}

	// 예측은 작업자 스레드가 계산한다. 끝나면 결과를 Swing의 스레드로 넘겨 창 아래 두 줄에 반영한다.
	private final PredictionWorker worker = new PredictionWorker
			(	request -> predictor.predict( request.start(), request.rule() ),
				(request, ending) -> SwingUtilities.invokeLater
				(	() ->
					{	statusLine.accept( request, ending );
						showStatusText();
					}
				)
			);

	private static	final Universe 	theInstance = new Universe();

	/** The default height and width of a Neighborhood in cells.
	 *  If it's too big, you'll run too slowly because
	 *  you have to update the entire block as a unit, so there's more
	 *  to do. If it's too small, you have too many blocks to check.
	 *  I've found that 8 is a good compromise.
	 */
	private static final int  DEFAULT_GRID_SIZE = 8;

	/** The size of the smallest "atomic" cell---a Resident object.
	 *  This size is extrinsic to a Resident (It's passed into the
	 *  Resident's "draw yourself" method.
	 */
	private static final int  DEFAULT_CELL_SIZE = 8;

	// The constructor is private so that the universe can be created
	// only by an outer-class method [Neighborhood.createUniverse()].

	private Universe()
	{	// Create the nested Cells that comprise the "universe." A bug
		// in the current implementation causes the program to fail
		// miserably if the overall size of the grid is too big to fit
		// on the screen.

		outermostCell = new Neighborhood
						(	DEFAULT_GRID_SIZE,
							new Neighborhood
							(	DEFAULT_GRID_SIZE,
								new Resident(ruleHolder)
							)
						);

		final Dimension PREFERRED_SIZE =
						new Dimension
						(  outermostCell.widthInCells() * DEFAULT_CELL_SIZE,
						   outermostCell.widthInCells() * DEFAULT_CELL_SIZE
						);

		setBackground	( Color.white	 );
		setPreferredSize( PREFERRED_SIZE );
		setOpaque		( true			 );
		getAccessibleContext().setAccessibleName("Main board");

		editor = new BoardEditor(outermostCell);
		mainState = readBoard();
		leftRule = new RuleSelector(mainState.rule(), this::changeRule);
		leftRule.setName("leftRule");
		leftRule.getAccessibleContext().setAccessibleName("Main rule");
		leftRule.setToolTipText("Select the rule for the editable board. Changing a rule restarts the comparison from this board.");
		history.reset(mainState.start().liveCount());
		comparison = new RuleComparison(mainState.start(), mainState.generation(), new HighLifeRule());
		comparisonPanel = new RuleComparisonPanel(outermostCell.widthInCells(), comparison.history(),
				this::changeComparisonRule);
		MouseAdapter drawing = new MouseAdapter() {
			public void mousePressed(MouseEvent e) {
				if (SwingUtilities.isLeftMouseButton(e) && contains(e.getPoint()) && cellPixels() > 0)
					stroke = new CellStroke(cellAt(e.getPoint()));
			}

			public void mouseDragged(MouseEvent e) {
				if (stroke != null && cellPixels() > 0) {
					stroke.extendTo(cellAt(e.getPoint()));
					repaint();
				}
			}

			public void mouseReleased(MouseEvent e) {
				if (stroke == null || !SwingUtilities.isLeftMouseButton(e)) return;
				CellStroke finished = stroke;
				stroke = null;
				if (cellPixels() > 0) {
					finished.extendTo(cellAt(e.getPoint()));
					commitEdit(finished);
				}
				repaint();
			}
		};
		addMouseListener(drawing);
		addMouseMotionListener(drawing);
		undoButton.setEnabled(false);
		undoButton.setToolTipText("Undo the last click or drag before the next generation");
		undoButton.addActionListener(e -> undoEdit());

		MenuSite.addLine( this, "Grid", "Clear",
			new ActionListener()
			{	public void actionPerformed(ActionEvent e)
				{	PredictionRequest request;
					synchronized( boardLock )
					{	outermostCell.clear();
						generationNumber = 0;
						editor.forgetEdit();
						history.reset(0);
						stroke = null;
						request = readBoardAfterChange();
					}
					chart.resetView();
					repaint();
					predictAgain( request );
				}
			}
		);

		MenuSite.addLine			// {=Universe.load.setup}
		(	this, "Grid", "Load",
			new ActionListener()
			{	public void actionPerformed(ActionEvent e)
				{	doLoad();
				}
			}
		);

		MenuSite.addLine
		(	this, "Grid", "Store",
			new ActionListener()
			{	public void actionPerformed(ActionEvent e)
				{	doStore();
				}
			}
		);

		MenuSite.addLine
		(	this, "Grid", "Exit",
			new ActionListener()
			{	public void actionPerformed(ActionEvent e)
		        {	System.exit(0);
		        }
			}
		);
		MenuSite.addLine
				(	this, "Rule", "Conway (B3/S23)",
						new ActionListener()
						{	public void actionPerformed(ActionEvent e)
						{	changeRule( new ConwayRule() );
						}
						}
				);

		MenuSite.addLine
				(	this, "Rule", "HighLife (B36/S23)",
						new ActionListener()
						{	public void actionPerformed(ActionEvent e)
						{	changeRule( new HighLifeRule() );
						}
						}
				);

		MenuSite.addLine
				(	this, "Rule", "Custom (B/S)...",
						new ActionListener()
						{	public void actionPerformed(ActionEvent e)
						{	leftRule.enterCustomRule();
						}
						}
				);

		Clock.instance().addClockListener //{=Universe.clock.subscribe}
		(	new Clock.Listener()
			{	public void tick()
				{	// 한 세대의 계산과 반영을 한 잠금 안에서 한다. 그 사이에 규칙이나 판이 바뀌지 않는다.
					synchronized( boardLock )
					{	if( outermostCell.figureNextState
							   ( Cell.DUMMY,Cell.DUMMY,Cell.DUMMY,Cell.DUMMY,
								 Cell.DUMMY,Cell.DUMMY,Cell.DUMMY,Cell.DUMMY
							   )
						  )
						{	outermostCell.transition();
						}
						++generationNumber;
						editor.forgetEdit();
						mainState = readBoard();
						history.record(generationNumber, mainState.start().liveCount());
						if (comparisonEnabled) comparison.advance(mainState.start(), generationNumber);
					}
					// 세대가 넘어간 것은 예측한 길을 따라간 것이다. 다시 예측하지 않고 창 아래의 숫자만 고친다.
					SwingUtilities.invokeLater
					(	() ->
						{	showStatus();
							stopClockIfFinished();
						}
					);
				}
			}
		);

		endingLabel.setFont( endingLabel.getFont().deriveFont(ENDING_FONT_SIZE) );
		statusBar.setBorder( BorderFactory.createEmptyBorder(4,8,4,8) );
		statusBar.add( stateLabel  );
		statusBar.add( endingLabel );

		final PredictionRequest first = mainState;
		SwingUtilities.invokeLater( () -> predictAgain(first) );
	}

	/** 창 아래 두 줄. 세대 수, 세포 수, 규칙과 예측한 결말을 보여 준다. */
	public JComponent statusBar()
	{	return statusBar;
	}

	JComponent editBar(JButton compareButton) {
		JPanel bar = new JPanel(new BorderLayout(6, 0));
		bar.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));
		JLabel hint = new JLabel("Click to toggle   ·   Drag to draw");
		editOptions.add(hint, "single");
		JPanel ruleControls = new JPanel(new BorderLayout(6, 0));
		JLabel mainLabel = new JLabel("Main rule");
		mainLabel.setLabelFor(leftRule);
		ruleControls.add(mainLabel, BorderLayout.WEST);
		ruleControls.add(leftRule, BorderLayout.CENTER);
		editOptions.add(ruleControls, "compare");
		bar.add(editOptions, BorderLayout.CENTER);
		JPanel actions = new JPanel(new GridLayout(1, 2, 6, 0));
		actions.add(undoButton);
		actions.add(compareButton);
		bar.add(actions, BorderLayout.EAST);
		return bar;
	}

	JComponent populationChart() {
		return chart;
	}

	JComponent comparisonPanel() {
		return comparisonPanel;
	}

	void setComparisonEnabled(boolean enabled) {
		synchronized (boardLock) {
			if (comparisonEnabled == enabled) return;
			comparisonEnabled = enabled;
			// Release the previous run on close and take a fresh snapshot on open.
			comparison.restart(mainState.start(), mainState.generation(), comparison.rule());
		}
		if (enabled) chart.shareScaleWith(comparisonPanel.populationChart());
		else chart.stopSharingScale();
		editModes.show(editOptions, enabled ? "compare" : "single");
		showStatus();
		if (!enabled) stopClockIfFinished();
	}

	int widthInCells() {
		return outermostCell.widthInCells();
	}

	private int cellPixels() {
		return getWidth() / outermostCell.widthInCells();
	}

	private Point cellAt(Point pixel) {
		int scale = cellPixels();
		int last = outermostCell.widthInCells() - 1;
		return new Point(Math.clamp(pixel.x / scale, 0, last), Math.clamp(pixel.y / scale, 0, last));
	}

	private void commitEdit(CellStroke finished) {
		PredictionRequest state;
		synchronized (boardLock) {
			if (!editor.apply(finished)) return;
			state = readBoardAfterChange();
		}
		predictAgain(state);
	}

	private void undoEdit() {
		PredictionRequest state;
		synchronized (boardLock) {
			if (!editor.undo()) return;
			state = readBoardAfterChange();
		}
		repaint();
		predictAgain(state);
	}

	/**
	 * 메인 판이 소멸이나 정지에 도달하고 비교 판도 변하지 않을 때 시계를 멈춘다.
	 * Go 메뉴도 Swing의 스레드에서 시계를 켜고 끄므로, 여기서 끄는 것과 메뉴가 엇갈리지 않는다.
	 * 한 세대씩 넘기는 Go > Tick은 시계를 켜지 않으므로 그대로 된다.
	 */
	private void stopClockIfFinished()
	{	synchronized (boardLock) {
			if (statusLine.isFinished() && (!comparisonEnabled || comparison.settled()))
				Clock.instance().stop();
		}
	}

	/** statusLine이 만든 글자를 두 글자 칸에 올린다. Swing의 스레드에서 부른다. */
	private void showStatusText()
	{	stateLabel.setText ( statusLine.stateText()  );
		endingLabel.setText( statusLine.endingText() );
		endingLabel.setForeground( statusLine.endingColor() );
	}

	/** 규칙을 바꾼다. 규칙을 바꾸는 곳은 모두 이 메서드를 거친다. 그래야 다시 예측하는 것이 빠지지 않는다 (ADR 004). */
	private void changeRule( Rule rule )
	{	PredictionRequest request;
		synchronized( boardLock )
		{	Rule previous = ruleHolder.current();
			if (previous.getClass() == rule.getClass() && previous.toString().equals(rule.toString())) return;
			ruleHolder.change( rule );
			request = readBoardAfterChange();
		}
		leftRule.setRule(rule);
		if (rule instanceof BirthSurvivalRule custom) comparisonPanel.rememberCustom(custom);
		predictAgain( request );
	}

	/** Re-seed only the right board when its rule changes. Both boards use the same clock. */
	private void changeComparisonRule(Rule rule) {
		synchronized (boardLock) {
			comparison.restart(mainState.start(), mainState.generation(), rule);
		}
		showStatus();
	}

	/** 지금의 판, 규칙, 세대 번호, 변경 번호를 함께 읽는다. boardLock을 잡은 채로 부른다. */
	private PredictionRequest readBoard()
	{	LiveCellCollector collector = new LiveCellCollector();
		outermostCell.transfer( collector, new Point(0,0), Cell.STORE );	// STORE: 판 → collector (읽기)

		return new PredictionRequest
				(	new Generation( collector.cells(), outermostCell.widthInCells() ),
					ruleHolder.current(), generationNumber, changeNumber
				);
	}

	/** 판이나 규칙을 바꾼 직후에 부른다. 변경 번호를 올리고 바뀐 상태를 읽는다. boardLock을 잡은 채로 부른다. */
	private PredictionRequest readBoardAfterChange()
	{	++changeNumber;
		mainState = readBoard();
		history.record(generationNumber, mainState.start().liveCount());
		if (comparisonEnabled) comparison.restart(mainState.start(), generationNumber, comparison.rule());
		return mainState;
	}

	/** 창 아래 두 줄을 이 상태로 고치고, 이 상태로 결말을 다시 예측하게 한다. Swing의 스레드에서 부른다. */
	private void predictAgain( PredictionRequest request )
	{	showStatus();
		worker.request( request );		// 계산은 작업자 스레드가 한다. 여기서는 기다리지 않는다
	}

	/** 창 아래 두 줄을 이 상태로 고친다. Swing의 스레드에서 부른다. */
	private void showStatus()
	{	PredictionRequest state;
		Generation right;
		boolean canUndo;
		synchronized (boardLock) {
			state = mainState;
			right = comparisonEnabled ? comparison.right() : null;
			differences = comparisonEnabled ? comparison.differences() : Set.of();
			canUndo = editor.canUndo();
		}
		statusLine.update(state.generation(), state.start().liveCount(), state.rule().toString(), state.change());
		showStatusText();
		undoButton.setEnabled(canUndo);
		chart.refresh();
		if (right != null) comparisonPanel.showState(state.generation(), right, differences);
		repaint();
	}

	/** Singleton Accessor. The Universe object itself is manufactured
	 *  in Neighborhood.createUniverse()
	 */

	public static Universe instance()
	{	return theInstance;
	}

	private void doLoad()
	{	PredictionRequest request = null;	// 판을 건드리지 않고 끝나면 null로 남는다
		try
		{
			FileInputStream in = new FileInputStream(
			   Files.userSelected(".",".life","Life File","Load"));

			Clock.instance().stop();		// stop the game and

			// stop()은 이미 돌고 있는 세대가 끝나기를 기다리지 않는다. 그래서 판을 건드릴 때는 잠금을 잡는다.
			// 파일을 읽는 동안에는 잠금을 잡지 않는다.
			Storable memento;
			synchronized( boardLock )
			{	outermostCell.clear();			// clear the board.
				memento = outermostCell.createMemento();
				generationNumber = 0;
				editor.forgetEdit();
				history.reset(0);
				stroke = null;
				request = readBoardAfterChange();
			}
			chart.resetView();

			memento.load( in );

			synchronized( boardLock )
			{	outermostCell.transfer( memento, new Point(0,0), Cell.LOAD );
				request = readBoardAfterChange();
			}

			in.close();
		}
		catch( IOException theException )
		{	JOptionPane.showMessageDialog( null, "Read Failed!",
					"The Game of Life", JOptionPane.ERROR_MESSAGE);
		}
		repaint();
		if( request != null )
			predictAgain( request );
	}

	private void doStore()
	{	try
		{
			FileOutputStream out = new FileOutputStream(
				  Files.userSelected(".",".life","Life File","Write"));

			Clock.instance().stop();		// stop the game

			Storable memento;
			synchronized( boardLock )		// 세대가 넘어가는 도중의 판을 저장하지 않게 한다
			{	memento = outermostCell.createMemento();
				outermostCell.transfer( memento, new Point(0,0), Cell.STORE );
			}
			memento.flush(out);

			out.close();
		}
		catch( IOException theException )
		{	JOptionPane.showMessageDialog( null, "Write Failed!",
					"The Game of Life", JOptionPane.ERROR_MESSAGE);
		}
	}

	/** Override paint to ask the outermost Neighborhood
	 *  (and any subcells) to draw themselves recursively.
	 *  All knowledge of screen size is also encapsulated.
	 *  (The size is passed into the outermost <code>Cell</code>.)
	 */

	public void paint(Graphics g)
	{
		Rectangle panelBounds = getBounds();

		// The panel bounds is relative to the upper-left
		// corner of the screen. Pretend that it's at (0,0)
		panelBounds.x = 0;
		panelBounds.y = 0;
		synchronized (boardLock) {
			outermostCell.redraw(g, panelBounds, true);
		}
		RuleComparisonPanel.paintDifferences(g, differences, cellPixels());
		if (stroke != null && stroke.isDrag()) {
			int size = cellPixels();
			g.setColor(new Color(44, 117, 151));
			stroke.forEachCell((x, y) -> g.fillRect(x * size + 1, y * size + 1, size - 1, size - 1));
		}
	}

}

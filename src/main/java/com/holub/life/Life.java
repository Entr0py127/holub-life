package com.holub.life;

import java.awt.*;
import javax.swing.*;
import com.holub.ui.MenuSite;

/*******************************************************************
 * An implemenation of Conway's Game of Life.
 *
 * @include /etc/license.txt
 */

public final class Life extends JFrame
{
	private static final int COLUMN_GAP = 8;
	private final JPanel columns = new JPanel(new GridLayout(1, 0, COLUMN_GAP, 0));
	private static final String COMPARE_LABEL = "COMPARE";
	private final JButton compareButton = new JButton(COMPARE_LABEL);
	private final int minimumColumnWidth;
	private int singleWindowWidth;

	public static void main( String[] arguments )
	{	SwingUtilities.invokeLater(Life::new);
	}

	private Life()
	{	super( "The Game of Life. "
					+"(c)2003 Allen I. Holub <http://www.holub.com>");

		// Must establish the MenuSite very early in case
		// a subcomponent puts menus on it.
		MenuSite.establish( this );		//{=life.java.establish}

		setDefaultCloseOperation	( EXIT_ON_CLOSE 		);
		Universe game = Universe.instance();
		JPanel main = new JPanel(new BorderLayout());
		compareButton.setName("compareButton");
		compareButton.addActionListener(event -> toggleComparison(game));
		JComponent controls = game.editBar(compareButton);
		minimumColumnWidth = Math.max(320, controls.getMinimumSize().width);
		main.add(controls, BorderLayout.NORTH);
		main.add(boardSlot(game, game.widthInCells()), BorderLayout.CENTER);
		JPanel footer = new JPanel(new BorderLayout());
		footer.add(game.statusBar(), BorderLayout.NORTH);
		footer.add(game.populationChart(), BorderLayout.CENTER);
		main.add(footer, BorderLayout.SOUTH);

		columns.add(main);
		setContentPane(columns);
		pack();
		Rectangle screen = usableScreen();
		updateMinimumSize(screen);
		setSize(Math.min(getWidth(), screen.width), Math.min(getHeight(), screen.height));
		setLocationRelativeTo(null);
		setVisible( true );
	}

	private void toggleComparison(Universe game) {
		JComponent comparison = game.comparisonPanel();
		boolean opening = comparison.getParent() == null;
		int targetWidth;
		if (opening) {
			singleWindowWidth = getWidth();
			targetWidth = singleWindowWidth + columns.getWidth() + COLUMN_GAP;
			columns.add(comparison);
		} else {
			targetWidth = singleWindowWidth;
			columns.remove(comparison);
		}
		compareButton.setText(opening ? "CLOSE" : COMPARE_LABEL);
		game.setComparisonEnabled(opening);

		Rectangle screen = usableScreen();
		updateMinimumSize(screen);
		if ((getExtendedState() & MAXIMIZED_BOTH) == 0) {
			int width = Math.clamp(targetWidth, getMinimumSize().width, screen.width);
			int height = Math.min(getHeight(), screen.height);
			int x = Math.clamp(getX(), screen.x, screen.x + screen.width - width);
			int y = Math.clamp(getY(), screen.y, screen.y + screen.height - height);
			setBounds(x, y, width, height);
		}
		columns.revalidate();
		columns.repaint();
	}

	private Rectangle usableScreen() {
		GraphicsConfiguration screen = getGraphicsConfiguration();
		Rectangle bounds = screen.getBounds();
		Insets insets = Toolkit.getDefaultToolkit().getScreenInsets(screen);
		return new Rectangle(bounds.x + insets.left, bounds.y + insets.top,
				bounds.width - insets.left - insets.right, bounds.height - insets.top - insets.bottom);
	}

	private void updateMinimumSize(Rectangle screen) {
		int count = columns.getComponentCount();
		Insets frame = getInsets();
		int width = minimumColumnWidth * count + (count - 1) * COLUMN_GAP + frame.left + frame.right;
		setMinimumSize(new Dimension(Math.min(width, screen.width), Math.min(440, screen.height)));
	}

	/** Keep both grids centered and large enough for the same whole-pixel cell size. */
	static JPanel boardSlot(JComponent board, int widthInCells) {
		JPanel slot = new JPanel(null) {
			@Override
			public void doLayout() {
				int side = Math.min(getWidth(), getHeight()) / widthInCells * widthInCells;
				board.setBounds((getWidth() - side) / 2, (getHeight() - side) / 2, side, side);
			}
		};
		slot.setPreferredSize(board.getPreferredSize());
		slot.setMinimumSize(new Dimension(widthInCells, widthInCells));
		slot.add(board);
		return slot;
	}
}

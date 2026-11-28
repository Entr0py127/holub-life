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
		main.add(game.editBar(), BorderLayout.NORTH);
		main.add(boardSlot(game, game.widthInCells()), BorderLayout.CENTER);
		JPanel footer = new JPanel(new BorderLayout());
		footer.add(game.statusBar(), BorderLayout.NORTH);
		footer.add(game.populationChart(), BorderLayout.CENTER);
		main.add(footer, BorderLayout.SOUTH);

		JPanel columns = new JPanel(new GridLayout(1, 2, 8, 0));
		columns.add(main);
		columns.add(game.comparisonPanel());
		setContentPane(columns);
		pack();
		GraphicsConfiguration screen = getGraphicsConfiguration();
		Rectangle bounds = screen.getBounds();
		Insets insets = Toolkit.getDefaultToolkit().getScreenInsets(screen);
		int usableWidth = bounds.width - insets.left - insets.right;
		int usableHeight = bounds.height - insets.top - insets.bottom;
		setMinimumSize(new Dimension(Math.min(660, usableWidth), Math.min(440, usableHeight)));
		setSize(Math.min(getWidth(), usableWidth), Math.min(getHeight(), usableHeight));
		setLocationRelativeTo(null);
		setVisible( true );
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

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
	private static JComponent universe;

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
		getContentPane().setLayout	( new BorderLayout()	);
		getContentPane().add( Universe.instance(), BorderLayout.CENTER); //{=life.java.install}
		Universe game = Universe.instance();
		getContentPane().add(game.editBar(), BorderLayout.NORTH);
		JPanel footer = new JPanel(new BorderLayout());
		footer.add(game.statusBar(), BorderLayout.NORTH);
		footer.add(game.populationChart(), BorderLayout.CENTER);
		getContentPane().add(footer, BorderLayout.SOUTH);

		pack();
		setVisible( true );
	}
}

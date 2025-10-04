package com.ayaan.chess;//imposrts
import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.io.IOException;

public class ChessApp extends JFrame implements ActionListener {//MAIN CLASS
    //instance variables
    private final Color lBlue = new Color(173, 216, 230);
    private final JPanel pane = new JPanel(new GridBagLayout());
    private final GridBagConstraints g = new GridBagConstraints();
    private JLabel title;
    private JButton passNPlay;
    private JButton enginePlay;
    private JButton onlinePlay;
    private JButton loadLastGame;

    //constructor
    public ChessApp(){
        //make window
        setBounds(0, 0, 400, 400);
        Container c = getContentPane();
        pane.setBackground(lBlue);
        setTitle("Ayaan's Chess");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        this.requestFocusInWindow();
        c.add(pane);

        //title label
        title = new JLabel("Ayaan's Chess");
        title.setFont(new Font("Arial", Font.BOLD, 24));
        g.gridx = 0;
        g.gridy = 0;
        g.gridwidth = 8;
        g.insets = new Insets(20, 0, 20, 0);
        g.anchor = GridBagConstraints.CENTER;
        g.fill = GridBagConstraints.NONE;
        title.setFocusable(false);
        pane.add(title, g);

        //buttons for different gamemodes
        passNPlay = new JButton("Pass N' Play");
        g.gridx = 0;
        g.gridy = 1;
        g.gridwidth = 8;
        g.fill = GridBagConstraints.HORIZONTAL;
        passNPlay.setFocusable(false);
        passNPlay.addActionListener(this);
        pane.add(passNPlay, g);

        enginePlay = new JButton("Learn With Engine");
        g.gridx = 0;
        g.gridy = 2;
        g.gridwidth = 8;
        g.fill = GridBagConstraints.HORIZONTAL;
        enginePlay.setFocusable(false);
        enginePlay.addActionListener(this);
        pane.add(enginePlay, g);

        onlinePlay = new JButton("Play on LAN");
        g.gridx = 0;
        g.gridy = 3;
        g.gridwidth = 8;
        g.fill = GridBagConstraints.HORIZONTAL;
        onlinePlay.setFocusable(false);
        onlinePlay.addActionListener(this);
        pane.add(onlinePlay, g);

        loadLastGame = new JButton("Review Last Game");
        g.gridx = 0;
        g.gridy = 4;
        g.gridwidth = 8;
        g.fill = GridBagConstraints.HORIZONTAL;
        loadLastGame.setFocusable(false);
        loadLastGame.addActionListener(this);
        pane.add(loadLastGame, g);

        this.setVisible(true);//set window visible

    }
    @Override
    public void actionPerformed(ActionEvent e) {//process button clicks
        if(e.getSource()== passNPlay) {
            new Game(0, "Invalid", -1);
            this.dispose();
        } else if(e.getSource() == onlinePlay){
            new Game(1, "localhost", 2000);//for testing purpose, in real-world could be changed to a real machine host
            this.dispose();

        } else if(e.getSource() == enginePlay){
            new Game(2, "Invalid", -1);
            this.dispose();
        } else if(e.getSource() == loadLastGame){
            new Game(2, "Invalid", -1);
            this.dispose();
        }

    }

    public static void main(String[] args){//MAIN METHOD
        //make a new thread to be able to run server and gui at the same time
        //only relevant for testing, can be taken out if a server machine is always running
        new Thread(() -> {
            try {
                ChessServer server = new ChessServer(2000);
                server.start();
            } catch (IOException e) {
                System.out.println("server already exists");
            } catch (Exception e) {
                System.out.println("Exception on server creation");;
            }
        }).start();
        SwingUtilities.invokeLater(ChessApp::new);//start gui on new thread
    }
}

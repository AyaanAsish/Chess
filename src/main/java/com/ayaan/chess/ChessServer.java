package com.ayaan.chess;

import java.io.*;
import java.net.*;

public class ChessServer {
    //instance variables
    private ServerSocket serverSocket;
    private ClientHandler whitePlayer;
    private ClientHandler blackPlayer;
    private Game f;

    //constructor
    public ChessServer(int port) throws IOException {//starts thw server
        f = new Game(4, "Invalid", -1);
        f.setVisible(false);
        try {
            serverSocket = new ServerSocket(port);
        }catch(Exception e){
            System.out.println("server already made");
        }
        System.out.println("Server started on port " + port);
    }

    public void start() {
        try {
            // Accept White player
            System.out.println("Waiting for White player...");
            Socket whiteSocket = serverSocket.accept();
            whitePlayer = new ClientHandler(whiteSocket, "White");
            whitePlayer.sendMessage("COLOR White");
            new Thread(whitePlayer).start();
            System.out.println("White player connected");

            // Accept Black player
            System.out.println("Waiting for Black player...");
            Socket blackSocket = serverSocket.accept();
            blackPlayer = new ClientHandler(blackSocket, "Black");
            blackPlayer.sendMessage("COLOR Black");
            new Thread(blackPlayer).start();
            System.out.println("Black player connected");

            // Start game
            broadcast("START");
        } catch (IOException e) {
            System.out.println("problem in making the server");
        }
    }

    private void broadcast(String message) {//send message to both clients
        if (whitePlayer != null) whitePlayer.sendMessage(message);
        if (blackPlayer != null) blackPlayer.sendMessage(message);
    }

    private class ClientHandler implements Runnable {//class to handle clients
        //instance variables
        private Socket socket;
        private String color;
        private BufferedReader in;
        private PrintWriter out;

        //constructor
        public ClientHandler(Socket socket, String color) throws IOException {
            this.socket = socket;
            this.color = color;
            this.in = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            this.out = new PrintWriter(socket.getOutputStream(), true);
        }

        public void sendMessage(String message) {
            out.println(message);
        }

        //gets info from a client
        @Override
        public void run() {
            try {
                String message;
                while ((message = in.readLine()) != null) {
                    processMessage(message);
                }
            } catch (IOException e) {
                System.out.println(color + " player disconnected");
            } finally {
                try {
                    socket.close();
                } catch (IOException e) {
                    e.printStackTrace();
                }
            }
        }

        //method to process a message that comes in
        private void processMessage(String message) {
            String[] parts = message.split(" ", 2);
            String command = parts[0];
            String data = parts.length > 1 ? parts[1] : "";

            switch (command) {//get the move and update server state
                case "MOVE":
                    if (color.equals(f.getCurrentTurn())) {
                        if (move(data)) {
                            move(f.getMove(data));
                            System.out.println("Valid move by " + color + ": " + data);
                            broadcast("VALID " + data);
                            f.setCurrentTurn(f.getCurrentTurn().equals("White") ? "Black" : "White");
                            if (f.checkEnd()) {
                                broadcast("GAME_END " + determineResult());
                                closeConnections();
                            }
                        } else {
                            System.out.println("Sending INVALID to " + color + ": " + data);
                            sendMessage("INVALID " + data);
                        }
                    } else {
                        System.out.println("Sending INVALID (Not your turn) to " + color + ": " + data);
                        sendMessage("INVALID Not your turn");
                    }
                    break;
                case "RESIGN"://give win to opponent
                    if (color.equals("White")) {
                        f.addWhiteMove("1/0");
                        f.addBlackMove("0/1");
                    } else {
                        f.addWhiteMove("0/1");
                        f.addBlackMove("1/0");
                    }
                    broadcast("GAME_END " + color + " resigns");
                    closeConnections();
                    break;
                case "DRAW_OFFER"://send draw offer
                    ClientHandler other = color.equals("White") ? blackPlayer : whitePlayer;
                    other.sendMessage("DRAW_OFFER " + color);
                    break;
                case "DRAW_ACCEPT"://if draw is accepted
                    if (color.equals("White")) {
                        f.addWhiteMove("1/2-1/2");
                    } else {
                        f.addBlackMove("1/2-1/2");
                    }
                    broadcast("GAME_END Draw");
                    closeConnections();
                    break;
            }
        }
    }

    private boolean move(String moveName) {//see if a move is possible
        int[] m = f.getMove(moveName);
        if (m == null) {
            System.out.println("Invalid move format: " + moveName);
            return false;
        }
        return f.tryMove(m[0], m[1], m[2], m[3], false, f.getCurrentTurn(), false);
    }

    private void move(int[] m) {//does a move
        f.tryMove(m[0], m[1], m[2], m[3], true, f.getCurrentTurn(), false);
    }

    private String determineResult() {//check if checkmate or stalemate
        if (f.isCheckmate(f.getCurrentTurn(), f.getB())) {
            return (f.getCurrentTurn().equals("White") ? "Black" : "White") + " wins";
        }
        return "Stalemate";
    }

    private void closeConnections() {//close the server
        try {
            if (whitePlayer != null) whitePlayer.socket.close();
            if (blackPlayer != null) blackPlayer.socket.close();
            serverSocket.close();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

}//END CLASS

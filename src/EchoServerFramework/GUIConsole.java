/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package EchoServerFramework;

import javax.swing.*;
import java.awt.event.*;
import java.awt.*;
import java.io.IOException;
import java.io.File;

/**
 *
 * @author ricaa
 */
public class GUIConsole extends JFrame implements ChatIF {

    ChatClient client;

    private JButton openB = new JButton("Login");
    private JButton closeB = new JButton("Logoff");
    private JButton sendB = new JButton("Send");
    private JButton quitB = new JButton("Quit");
    private JButton fileListB = new JButton("File List");
    private JButton downloadB = new JButton("Download");
    private JButton browseB = new JButton("Browse");
    private JButton saveB = new JButton("Save");

    private File selectedFile;
    private JComboBox<String> fileListBox = new JComboBox<>();

    private JTextField portTxF = new JTextField("5555");
    private JTextField hostTxF = new JTextField("127.0.0.1");
    private JTextField userTxF = new JTextField("");
    private JTextField messageTxF = new JTextField("");

    private JLabel portLB = new JLabel("Port: ", JLabel.RIGHT);
    private JLabel hostLB = new JLabel("Host: ", JLabel.RIGHT);
    private JLabel userLB = new JLabel("Username: ", JLabel.RIGHT);
    private JLabel messageLB = new JLabel("Message: ", JLabel.RIGHT);
    private JTextArea messageList = new JTextArea();

    public GUIConsole(String host, int port) {
        super("Simple Chat GUI");
        setSize(360, 400);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        hostTxF.setText(host);
        portTxF.setText(String.valueOf(port));
        setLayout(new BorderLayout(5, 5));
        JPanel bottom = new JPanel();
        add("Center", messageList);
        add("South", bottom);
        bottom.setLayout(new GridLayout(9, 2, 5, 5));
        bottom.add(hostLB);
        bottom.add(hostTxF);
        bottom.add(portLB);
        bottom.add(portTxF);
        bottom.add(userLB);
        bottom.add(userTxF);
        bottom.add(messageLB);
        bottom.add(messageTxF);
        bottom.add(openB);
        bottom.add(sendB);
        bottom.add(browseB);
        bottom.add(saveB);
        bottom.add(fileListB);
        bottom.add(fileListBox);
        bottom.add(downloadB);
        bottom.add(new JLabel());  // Keeps Close and Quit together on the last row
        bottom.add(closeB);
        bottom.add(quitB);
        setVisible(true);

        //All event handlers here
        sendB.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                //send();
                if (client == null || !client.isConnected()) {
                    display("Open a connection first.");
                } else if (!messageTxF.getText().isBlank()) {
                    client.handleMessageFromClientUI(messageTxF.getText());
                    messageTxF.setText("");
                }
            }
        });

        openB.addActionListener(new ActionListener() {
            public void actionPerformed(ActionEvent e) {
                if (client != null && client.isConnected()) {
                    display("You are already connected\n");
                } else {
                    String host = hostTxF.getText().trim();
                    String userName = userTxF.getText().trim();

                    if (userName.isEmpty()) {
                        display("Enter a username first.");
                        return;
                    }

                    int port;
                    try {
                        port = Integer.parseInt(portTxF.getText().trim());
                        if (port < 1 || port > 65535) {
                            throw new NumberFormatException();
                        }
                    } catch (NumberFormatException ex) {
                        display("Enter a port from 1 to 65535.");
                        return;
                    }

                    connectToServer(host, port, userName);
                }
            }
        });

        browseB.addActionListener(e -> {
            JFileChooser chooser = new JFileChooser();

            if (chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
                selectedFile = chooser.getSelectedFile();
                display("Selected file: " + selectedFile.getName());
            }
        });

        saveB.addActionListener(e -> {
            if (selectedFile == null) {
                display("Browse and select a file first.");
                return;
            }

            if (client == null || !client.isConnected()) {
                display("Open a connection first.");
                return;
            }

            try {
                client.uploadFile(selectedFile);
            } catch (IOException ex) {
                display("Could not upload the file: " + ex.getMessage());
            }
        });

        fileListB.addActionListener(e -> {
            if (client == null || !client.isConnected()) {
                display("Open a connection first.");
                return;
            }

            try {
                client.requestFileList();
            } catch (IOException ex) {
                display("Could not request the file list: " + ex.getMessage());
            }
        });

        downloadB.addActionListener(e -> {
            if (client == null || !client.isConnected()) {
                display("Open a connection first.");
                return;
            }

            String fileName = (String) fileListBox.getSelectedItem();
            if (fileName == null) {
                display("Click File List and select a file first.");
                return;
            }

            try {
                client.requestDownload(fileName);
            } catch (IOException ex) {
                display("Could not request the download: " + ex.getMessage());
            }
        });

        closeB.addActionListener(e -> {
            if (client != null && client.isConnected()) {
                client.handleClientCommand("#logoff");
            }
        });

        quitB.addActionListener(e -> {
            if (client != null) {
                client.quit();
            }
            dispose();
        });

    }

    public void showFileList(String[] fileNames) {
        SwingUtilities.invokeLater(() -> {
            fileListBox.setModel(new DefaultComboBoxModel<>(fileNames));

            if (fileNames.length == 0) {
                display("No files have been uploaded yet.");
            }
        });
    }

    public void display(String message) {
        SwingUtilities.invokeLater(() -> messageList.append(message.trim() + "\n"));
    }

    public void connectToServer(String host, int port, String userName) {
        try {
            client = new ChatClient(host, port, this, userName);
        } catch (IOException exception) {
            display("Could not connect:" + exception.getMessage());
        }
    }

    //Test driver
    public static void main(String[] args) {
        GUIConsole gui = new GUIConsole("127.0.0.1", 5555);
    }

}

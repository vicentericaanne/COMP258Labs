package EchoServerFramework;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.InvalidPathException;
import java.util.ArrayList;

/**
 * This class overrides some of the methods defined in the abstract superclass
 * in order to give more functionality to the client.
 */
public class ChatClient extends AbstractClient {
    //Instance variables **********************************************

    /**
     * The interface type variable. It allows the implementation of the display
     * method in the client.
     */
    ChatIF clientUI;

    public String getUserName() {
        return userName;
    }

    public void setUserName() {
        this.userName = userName;
    }

    private String userName;

    //Constructors ****************************************************
    /**
     * Constructs an instance of the chat client.
     *
     * @param host The server to connect to.
     * @param port The port number to connect on.
     * @param clientUI The interface type variable.
     */
    public ChatClient(String host, int port, ChatIF clientUI)
            throws IOException {
        super(host, port); //Call the superclass constructor
        this.clientUI = clientUI;
        openConnection();
    }

    public ChatClient(String host, int port, ChatIF clientUI, String userName)
            throws IOException {
        super(host, port); //Call the superclass constructor
        this.clientUI = clientUI;
        openConnection();

        Envelope env = new Envelope("login", userName, "");
        sendToServer(env);

    }

    //Instance methods ************************************************
    /**
     * This method handles all data that comes in from the server.
     *
     * @param msg The message from the server.
     */
    @Override
    public void handleMessageFromServer(Object msg) {
        if (msg instanceof Envelope env
                && "#ftplist".equals(env.getCommand())
                && env.getArg2() instanceof String[] fileNames) {

            if (clientUI instanceof GUIConsole gui) {
                gui.showFileList(fileNames);
            } else {
                clientUI.display(String.join(", ", fileNames));
            }
            return;
        }
        if (msg instanceof Envelope env && "#ftpget".equals(env.getCommand())) {
            String fileName = env.getArg1();

            if (fileName == null || fileName.isBlank()
                    || fileName.equals(".") || fileName.equals("..")
                    || fileName.contains("/") || fileName.contains("\\")
                    || fileName.contains(":")
                    || !(env.getArg2() instanceof byte[] fileData)) {
                clientUI.display("Invalid file received from server.");
                return;
            }

            try {
                Path downloadsFolder = Path.of("downloads");
                Files.createDirectories(downloadsFolder);

                Path destination = downloadsFolder.resolve(fileName);
                Files.write(destination, fileData);

                clientUI.display("Downloaded to: " + destination.toAbsolutePath());
            } catch (IOException | InvalidPathException ex) {
                clientUI.display("Could not save the download: " + ex.getMessage());
            }
            return;
        }
        if (msg instanceof Envelope env
                && "who".equals(env.getCommand())
                && env.getArg2() instanceof ArrayList<?> users) {

            clientUI.display("Users in your room:");
            for (Object user : users) {
                clientUI.display(String.valueOf(user));
            }
            return;
        }
        clientUI.display(msg.toString());
    }

    public void uploadFile(File file) throws IOException {
        byte[] fileData = Files.readAllBytes(file.toPath());
        Envelope env = new Envelope("#ftpUpload", file.getName(), fileData);
        sendToServer(env);
    }

    public void requestFileList() throws IOException {
        sendToServer(new Envelope("#ftplist", null));
    }

    public void requestDownload(String fileName) throws IOException {
        sendToServer(new Envelope("#ftpget", fileName));
    }

    /**
     * This method handles all data coming from the UI
     *
     * @param message The message from the UI.
     */
    public void handleMessageFromClientUI(String message) {

        if (message.charAt(0) == '#') {

            handleClientCommand(message);

        } else {
            try {
                sendToServer(message);
            } catch (IOException e) {
                clientUI.display("Could not send message to server.  Terminating client.......");
                quit();
            }
        }
    }

    /**
     * This method terminates the client.
     */
    public void quit() {
        try {
            closeConnection();
        } catch (IOException e) {
        }
        System.exit(0);
    }

    public void connectionClosed() {

        System.out.println("Connection closed");

    }

    public void handleClientCommand(String message) {

        if (message.equals("#quit")) {
            clientUI.display("Shutting Down Client");
            quit();

        } else if (message.equals("#logoff")) {
            clientUI.display("Disconnecting from server");
            try {
                closeConnection();
            } catch (IOException e) {
            };

        } else if (message.indexOf("#setHost") > 0) {

            if (isConnected()) {
                clientUI.display("Cannot change host while connected");
            } else {
                setHost(message.substring(8, message.length()));
            }

        } else if (message.indexOf("#setPort") > 0) {

            if (isConnected()) {
                clientUI.display("Cannot change port while connected");
            } else {
                setPort(Integer.parseInt(message.substring(8, message.length())));
            }

        } else if (message.equals("#login")) {

            if (isConnected()) {
                clientUI.display("already connected");
            } else {

                try {

                    openConnection();
                } catch (IOException e) {
                    clientUI.display("failed to connect to server.");
                }
            }
        } else {
            String[] parts = message.trim().split("\\s+", 2);
            String command = parts[0];
            String argument = parts.length == 2 ? parts[1] : "";
            Envelope env;

            switch (command) {
                case "#join":
                    if (argument.isEmpty()) {
                        clientUI.display("Usage: #join <room>");
                        return;
                    }
                    env = new Envelope("join", argument);
                    break;

                case "#pm":
                    String[] pmParts = argument.split("\\s+", 2);
                    if (pmParts.length < 2) {
                        clientUI.display("Usage: #pm <username> <message>");
                        return;
                    }
                    env = new Envelope("pm", pmParts[0], pmParts[1]);
                    break;

                case "#yell":
                    if (argument.isEmpty()) {
                        clientUI.display("Usage: #yell <message>");
                        return;
                    }
                    env = new Envelope("yell", argument);
                    break;

                case "#who":
                    if (!argument.isEmpty()) {
                        clientUI.display("Usage: #who");
                        return;
                    }
                    env = new Envelope("who", null);
                    break;

                default:
                    clientUI.display("Unknown command: " + command);
                    return;
            }

            try {
                sendToServer(env);
            } catch (IOException ex) {
                clientUI.display("Could not send command: " + ex.getMessage());
            }
        }
    }

    @Override
    protected void connectionException(Exception exception) {
        clientUI.display("Connection to the server was lost.");
    }

}
//End of ChatClient class

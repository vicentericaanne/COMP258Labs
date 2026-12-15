package EchoServerFramework;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayList;

public class EchoServer extends AbstractServer {
    //Class variables *************************************************

    /**
     * The default port to listen on.
     */
    final public static int DEFAULT_PORT = 5555;

    //Constructors ****************************************************
    /**
     * Constructs an instance of the echo server.
     *
     * @param port The port number to connect on.
     */
    public EchoServer(int port) {

        super(port);

        try {
            this.listen(); //Start listening for connections
        } catch (Exception ex) {
            System.out.println("ERROR - Could not listen for clients!");
        }

    }

    //Instance methods ************************************************
    /**
     * This method handles any messages received from the client.
     *
     * @param msg The message received from the client.
     * @param client The connection from which the message originated.
     */
    public void handleMessageFromClient(Object msg, ConnectionToClient client) {
        System.out.println("Message received: " + msg + " from " + client);

        if (msg instanceof Envelope) {

            Envelope env = (Envelope) msg;
            handleEnvelopeCommand(env, client);
        } else {

            this.sendToAllClientsInRoom(client.getInfo("userName") + ": " + msg, client);
        }
    }

    /**
     * This method overrides the one in the superclass. Called when the server
     * starts listening for connections.
     */
    public void handleEnvelopeCommand(Envelope env, ConnectionToClient client) {
        String command = env.getCommand();

        if ("login".equals(command)) {
            String userName = env.getArg1().trim();
            client.setInfo("userName", userName);
            client.setInfo("room", "commons");

            sendToAllClients(userName + " has just joined.");

        } else if ("join".equals(command)) {
            String room = env.getArg1();
            client.setInfo("room", room);
            clientReply("You are now in " + room, client);

        } else if ("pm".equals(command)) {
            String recipient = env.getArg1();
            String sender = (String) client.getInfo("userName");
            String text = "[PM from " + sender + "] " + env.getArg2();

            for (Thread thread : getClientConnections()) {
                ConnectionToClient target = (ConnectionToClient) thread;

                if (recipient.equals(target.getInfo("userName"))) {
                    clientReply(text, target);
                    return;
                }
            }

            clientReply("User not found: " + recipient, client);

        } else if ("yell".equals(command)) {
            String sender = (String) client.getInfo("userName");
            sendToAllClients("[Yell] " + sender + ": " + env.getArg1());

        } else if ("who".equals(command)) {
            String room = (String) client.getInfo("room");
            ArrayList<String> users = new ArrayList<>();

            for (Thread thread : getClientConnections()) {
                ConnectionToClient target = (ConnectionToClient) thread;
                String name = (String) target.getInfo("userName");

                if (name != null && room != null && room.equals(target.getInfo("room"))) {
                    users.add(name);
                }
            }

            try {
                client.sendToClient(new Envelope("who", null, users));
            } catch (IOException ex) {
                System.out.println("Could not send the room list: " + ex.getMessage());
            }
        } else if ("#ftpUpload".equals(command)) {
            String fileName = env.getArg1();
            Object data = env.getArg2();

            if (fileName == null || fileName.isBlank()
                    || fileName.equals(".") || fileName.equals("..")
                    || fileName.contains("/") || fileName.contains("\\")
                    || fileName.contains(":")
                    || !(data instanceof byte[])) {
                clientReply("Invalid upload.", client);
                return;
            }

            try {
                Path uploadsFolder = Path.of("uploads");
                Files.createDirectories(uploadsFolder);

                Path destination = uploadsFolder.resolve(fileName);
                byte[] fileData = (byte[]) data;
                Files.write(destination, fileData);

                clientReply("Saved to server: " + fileName, client);

            } catch (IOException | InvalidPathException ex) {
                clientReply("Could not save the file: " + ex.getMessage(), client);
            }
        } else if ("#ftplist".equals(command)) {
            Path uploadsFolder = Path.of("uploads");

            try {
                Files.createDirectories(uploadsFolder);

                String[] fileNames;
                try (var paths = Files.list(uploadsFolder)) {
                    fileNames = paths
                            .filter(Files::isRegularFile)
                            .map(path -> path.getFileName().toString())
                            .sorted()
                            .toArray(String[]::new);
                }

                Envelope reply = new Envelope("#ftplist", null, fileNames);
                client.sendToClient(reply);

            } catch (IOException ex) {
                clientReply("Could not list uploaded files: " + ex.getMessage(), client);
            }
        } else if ("#ftpget".equals(command)) {
            String fileName = env.getArg1();

            if (fileName == null || fileName.isBlank()
                    || fileName.equals(".") || fileName.equals("..")
                    || fileName.contains("/") || fileName.contains("\\")
                    || fileName.contains(":")) {
                clientReply("Invalid filename.", client);
                return;
            }

            try {
                Path source = Path.of("uploads").resolve(fileName);

                if (!Files.isRegularFile(source, java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
                    clientReply("File is no longer available: " + fileName, client);
                    return;
                }

                byte[] fileData = Files.readAllBytes(source);
                Envelope reply = new Envelope("#ftpget", fileName, fileData);
                client.sendToClient(reply);

            } catch (IOException | InvalidPathException ex) {
                clientReply("Could not download the file: " + ex.getMessage(), client);
            }
        }
    }

    private void clientReply(String message, ConnectionToClient client) {
        try {
            client.sendToClient(message);
        } catch (IOException ex) {
            System.out.println("Could not reply to client: " + ex.getMessage());
        }
    }

    public void sendDirectlyToClient(Object msg, ConnectionToClient client) {
        Thread[] clientThreadList = getClientConnections();
        String room = client.getInfo("room").toString();

        for (int i = 0; i < clientThreadList.length; i++) {
            try {
                ConnectionToClient target = (ConnectionToClient) clientThreadList[i];
                String targetRoom = target.getInfo("room").toString();
                if (targetRoom.equals(room)) {
                    //((ConnectionToClient)clientThreadList[i]).sendToClient(msg);
                    target.sendToClient(msg);
                }
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        }
    }

    public void sendToAllClientsInRoom(Object msg, ConnectionToClient client) {
        Thread[] clientThreadList = getClientConnections();
        String room = client.getInfo("room").toString();

        for (int i = 0; i < clientThreadList.length; i++) {
            try {
                ConnectionToClient target = (ConnectionToClient) clientThreadList[i];
                String targetRoom = target.getInfo("room").toString();
                if (targetRoom.equals(room)) {
                    //((ConnectionToClient)clientThreadList[i]).sendToClient(msg);
                    target.sendToClient(msg);
                }
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        }
    }

    public void sendToAClient(Object msg, String user) {
        Thread[] clientThreadList = getClientConnections();

        for (int i = 0; i < clientThreadList.length; i++) {
            try {
                ConnectionToClient target = (ConnectionToClient) clientThreadList[i];
                String thisUser = target.getInfo("userName").toString();
                if (thisUser.equals(user)) {
                    //((ConnectionToClient)clientThreadList[i]).sendToClient(msg);
                    target.sendToClient(msg);
                }
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        }
    }

    protected void serverStarted() {
        System.out.println("Server listening for connections on port " + getPort());
    }

    /**
     * This method overrides the one in the superclass. Called when the server
     * stops listening for connections.
     */
    protected void serverStopped() {
        System.out.println("Server has stopped listening for connections.");
    }

    //Class methods ***************************************************
    /**
     * This method is responsible for the creation of the server instance (there
     * is no UI in this phase).
     *
     * @param args[0] The port number to listen on. Defaults to 5555 if no
     * argument is entered.
     */
    public static void main(String[] args) {
        //int port = 0; //Port to listen on
        //port = DEFAULT_PORT; //Set port to 5555
        int port = DEFAULT_PORT;
        if (args.length > 0) {
            port = Integer.parseInt(args[0]);
        }

        EchoServer sv = new EchoServer(port);

        try {
            sv.listen(); //Start listening for connections
        } catch (Exception ex) {
            System.out.println("ERROR - Could not listen for clients!");
        }

    }

    protected void clientConnected(ConnectionToClient client) {

        System.out.println("<Client Connected:" + client + ">");

    }

    @Override
    protected synchronized void clientDisconnected(ConnectionToClient client) {
        System.out.println("Client disconnected.");
    }

    @Override
    protected synchronized void clientException(ConnectionToClient client, Throwable exception) {
        clientDisconnected(client);
    }

}
//End of EchoServer class

package rs.raf.pds.v4.z5;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.Arrays;

import com.esotericsoftware.kryonet.Client;
import com.esotericsoftware.kryonet.Connection;
import com.esotericsoftware.kryonet.Listener;

import rs.raf.pds.v4.z5.messages.ChatMessage;
import rs.raf.pds.v4.z5.messages.InfoMessage;
import rs.raf.pds.v4.z5.messages.KryoUtil;
import rs.raf.pds.v4.z5.messages.ListUsers;
import rs.raf.pds.v4.z5.messages.Login;
import rs.raf.pds.v4.z5.messages.WhoRequest;
import rs.raf.pds.v4.z5.messages.PrivateMessage;
import rs.raf.pds.v4.z5.messages.HistoryRequest;
import rs.raf.pds.v4.z5.messages.RoomListResponse;
import rs.raf.pds.v4.z5.messages.RoomListRequest;
import rs.raf.pds.v4.z5.messages.MulticastMessage;
import rs.raf.pds.v4.z5.messages.InviteUserRequest;



public class ChatClient implements Runnable{

	public static int DEFAULT_CLIENT_READ_BUFFER_SIZE = 1000000;
	public static int DEFAULT_CLIENT_WRITE_BUFFER_SIZE = 1000000;
	
	private volatile Thread thread = null;
	
	volatile boolean running = false;
	
	final Client client;
	final String hostName;
	final int portNumber;
	final String userName;
    private String currentRoom = "GLOBAL"; 

	
	
	public ChatClient(String hostName, int portNumber, String userName) {
		this.client = new Client(DEFAULT_CLIENT_WRITE_BUFFER_SIZE, DEFAULT_CLIENT_READ_BUFFER_SIZE);
		
		this.hostName = hostName;
		this.portNumber = portNumber;
		this.userName = userName;
		KryoUtil.registerKryoClasses(client.getKryo());
		registerListener();
	}
	private void registerListener() {
		client.addListener(new Listener() {
			public void connected (Connection connection) {
				Login loginMessage = new Login(userName);
				client.sendTCP(loginMessage);
			}
			
			public void received (Connection connection, Object object) {
				if (object instanceof ChatMessage) {
					ChatMessage chatMessage = (ChatMessage)object;
					showChatMessage(chatMessage);
					return;
				}
				if (object instanceof PrivateMessage) {
			        PrivateMessage pm = (PrivateMessage)object;
			        System.out.println("PM od " + pm.getFrom() + ": " + pm.getTxt());
			        return;
			    }

				if (object instanceof ListUsers) {
					ListUsers listUsers = (ListUsers)object;
					showOnlineUsers(listUsers.getUsers());
					return;
				}
				
				if (object instanceof InfoMessage) {
					InfoMessage message = (InfoMessage)object;
					showMessage("Server:"+message.getTxt());
					return;
				}
				if (object instanceof RoomListResponse) {
				    RoomListResponse response = (RoomListResponse)object;
				    System.out.println("Postojeće sobe:");
				    if (response.rooms == null || response.rooms.isEmpty()) {
				        System.out.println("Nema soba.");
				    } else {
				        for (String room : response.rooms) {
				            System.out.println("- " + room);
				        }
				    }
				    return;
				}
				if (object instanceof MulticastMessage) {
				    MulticastMessage mm = (MulticastMessage)object;
				    System.out.println("[MULTI] " + mm.getFrom() + ": " + mm.getTxt());
				    return;
				}


				
			}
			
			public void disconnected(Connection connection) {
				
			}
		});
	}
	private void showChatMessage(ChatMessage chatMessage) {
		String editMark = chatMessage.isEdited() ? " (edited)" : "";
	    if (chatMessage.getReplyTo() != null) {
	        System.out.println("Reply to " + chatMessage.getReplyTo() + " | " 
	                           + chatMessage.getUser() + ": " + chatMessage.getTxt());
	    } else {
	    	System.out.println("[" + chatMessage.getId() + "] " + chatMessage.getUser() + ": " + chatMessage.getTxt()+ editMark);

	    }
	}

	private void showMessage(String txt) {
		System.out.println(txt);
	}
	private void showOnlineUsers(String[] users) {
		System.out.print("Server:");
		for (int i=0; i<users.length; i++) {
			String user = users[i];
			System.out.print(user);
			System.out.printf((i==users.length-1?"\n":", "));
		}
	}
	public void start() throws IOException {
		client.start();
	    connect();
		
		if (thread == null) {
			thread = new Thread(this);
			thread.start();
		}
	}
	public void stop() {
		Thread stopThread = thread;
		thread = null;
		running = false;
		if (stopThread != null)
			stopThread.interrupt();
	}
	
	public void connect() throws IOException {
		client.connect(1000, hostName, portNumber);
	}
	public void run() {
		System.out.println("DEBUG: run() thread startovan");
	    try (
	        BufferedReader stdIn = new BufferedReader(
	            new InputStreamReader(System.in)) // čitanje sa tastature
	    ) {
	        String userInput;
	        running = true;

	        while (running) {
	        	userInput = stdIn.readLine();
	            if (userInput == null || "BYE".equalsIgnoreCase(userInput)) {
	                running = false;
	            }
	            else if ("WHO".equalsIgnoreCase(userInput)) {
	                client.sendTCP(new WhoRequest());
	                System.out.println("UNEO SI:");
	            }
	            else if (userInput.startsWith("/pm")) {
	                String[] parts = userInput.split(" ", 3);
	                if (parts.length < 3) {
	                    System.out.println("Usage: /pm <user> <text>");
	                    continue;
	                }
	                client.sendTCP(new rs.raf.pds.v4.z5.messages.PrivateMessage(userName, parts[1], parts[2]));
	            }
	            else if (userInput.startsWith("/create")) {
	                String[] parts = userInput.split(" ", 2);
	                if (parts.length < 2) {
	                    System.out.println("Usage: /create <room>");
	                    continue;
	                }
	                client.sendTCP(new rs.raf.pds.v4.z5.messages.CreateRoomRequest(parts[1]));
	            }
	            else if (userInput.startsWith("/join")) {
	                String[] parts = userInput.split(" ", 2);
	                if (parts.length < 2) {
	                    System.out.println("Usage: /join <room>");
	                    continue;
	                }
	                currentRoom = parts[1]; 
	                client.sendTCP(new rs.raf.pds.v4.z5.messages.JoinRoomRequest(parts[1]));
	            }
	            else if (userInput.startsWith("/reply")) {
	                String[] parts = userInput.split(" ", 3);
	                if (parts.length < 3) {
	                    System.out.println("Usage: /reply <id> <text>");
	                    continue;
	                }
	                long replyId;
	                try {
	                    replyId = Long.parseLong(parts[1]);
	                } catch (NumberFormatException e) {
	                    System.out.println("Invalid message ID");
	                    continue;
	                }
	                ChatMessage msg = new ChatMessage(userName, parts[2], currentRoom);
	                msg.setReplyTo(replyId);
	                client.sendTCP(msg);
	            }
	            else if (userInput.startsWith("/edit")) {
	                String[] parts = userInput.split(" ", 3);
	                if (parts.length < 3) {
	                    System.out.println("Usage: /edit <id> <text>");
	                    continue;
	                }
	                long editId;
	                try {
	                    editId = Long.parseLong(parts[1]);
	                } catch (NumberFormatException e) {
	                    System.out.println("Invalid message ID");
	                    continue;
	                }
	                client.sendTCP(new rs.raf.pds.v4.z5.messages.EditMessageRequest(editId, parts[2]));
	            }
	            else if (userInput.startsWith("/history")) {
	                String[] parts = userInput.split(" ");
	                if (parts.length < 2) {
	                    System.out.println("Usage: /history <room> [offset]");
	                    continue;
	                }
	                String room = parts[1];
	                int offset = 0;
	                if (parts.length == 3) offset = Integer.parseInt(parts[2]);
	                client.sendTCP(new HistoryRequest(room, offset));
	            }
	            else if (userInput.equalsIgnoreCase("/rooms")) {
	                client.sendTCP(new rs.raf.pds.v4.z5.messages.RoomListRequest());
	            }
	            else if(userInput.startsWith("/multicast")) {
	            	String content = userInput.substring(11).trim(); 
	                String[] parts = content.split(" ", 2);
	                if(parts.length < 2){
	                    System.out.println("Usage: /multicast <user1,user2,...> <text>");
	                    continue;
	                }
	                String[] users = parts[0].split(",");
	                String text = parts[1];
	                System.out.println(Arrays.toString(users));
	                System.out.println(text);
	                client.sendTCP(new MulticastMessage(userName, text, users));
	            }
	            else if(userInput.startsWith("/invite")) {
	                String[] parts = userInput.split(" ", 3);
	                if(parts.length < 3){
	                    System.out.println("Usage: /invite <user> <room>");
	                    continue;
	                }
	                client.sendTCP(new InviteUserRequest(parts[2], parts[1]));
	            }

	            else {
	                ChatMessage message = new ChatMessage(userName, userInput, currentRoom);
	                client.sendTCP(message);
	            }

	            if (!client.isConnected() && running)
	                connect();
	        }

	    } catch (IOException e) {
	        e.printStackTrace();
	    } finally {
	        running = false;
	        System.out.println("CLIENT SE DISCONNECTUJE");
	        client.close();
	    }
	}

	public static void main(String[] args) {
		if (args.length != 3) {
		
            System.err.println(
                "Usage: java -jar chatClient.jar <host name> <port number> <username>");
            System.out.println("Recommended port number is 54555");
            System.exit(1);
        }
 
        String hostName = args[0];
        int portNumber = Integer.parseInt(args[1]);
        String userName = args[2];
        
        try{
        	ChatClient chatClient = new ChatClient(hostName, portNumber, userName);
        	chatClient.start();
        }catch(IOException e) {
        	e.printStackTrace();
        	System.err.println("Error:"+e.getMessage());
        	System.exit(-1);
        }
	}
}

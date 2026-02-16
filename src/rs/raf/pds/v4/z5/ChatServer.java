package rs.raf.pds.v4.z5;

import java.io.IOException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.Arrays;

import com.esotericsoftware.kryonet.Connection;
import com.esotericsoftware.kryonet.Listener;
import com.esotericsoftware.kryonet.Server;

import rs.raf.pds.v4.z5.messages.ChatMessage;
import rs.raf.pds.v4.z5.messages.InfoMessage;
import rs.raf.pds.v4.z5.messages.KryoUtil;
import rs.raf.pds.v4.z5.messages.ListUsers;
import rs.raf.pds.v4.z5.messages.Login;
import rs.raf.pds.v4.z5.messages.WhoRequest;
import rs.raf.pds.v4.z5.messages.CreateRoomRequest;
import rs.raf.pds.v4.z5.messages.JoinRoomRequest;
import rs.raf.pds.v4.z5.messages.PrivateMessage;
import rs.raf.pds.v4.z5.messages.EditMessageRequest;
import rs.raf.pds.v4.z5.messages.HistoryRequest;
import rs.raf.pds.v4.z5.messages.RoomListRequest;
import rs.raf.pds.v4.z5.messages.RoomListResponse;
import rs.raf.pds.v4.z5.messages.MulticastMessage;
import rs.raf.pds.v4.z5.messages.InviteUserRequest;



import java.util.List;
import java.util.Set;
import java.util.ArrayList;
import java.util.concurrent.atomic.AtomicLong;

public class ChatServer implements Runnable{

	private volatile Thread thread = null;
	
	volatile boolean running = false;
	final Server server;
	final int portNumber;
	ConcurrentMap<String, Connection> userConnectionMap = new ConcurrentHashMap<String, Connection>();
	ConcurrentMap<Connection, String> connectionUserMap = new ConcurrentHashMap<Connection, String>();
	
	ConcurrentMap<String, List<ChatMessage>> roomMessages = new ConcurrentHashMap<>();
	ConcurrentMap<String, Set<String>> roomUsers = new ConcurrentHashMap<>();
	AtomicLong messageCounter = new AtomicLong(1);

	public ChatServer(int portNumber) {
	    this.server = new Server();

	    this.portNumber = portNumber;
	    KryoUtil.registerKryoClasses(server.getKryo());

	    roomMessages.put("GLOBAL", new ArrayList<>());
	    roomUsers.put("GLOBAL", ConcurrentHashMap.newKeySet());

	    registerListener();
	}
	private void registerListener() {
		server.addListener(new Listener() {
			public void received (Connection connection, Object object) {
				if (object instanceof Login) {
					Login login = (Login)object;
					newUserLogged(login, connection);
					connection.sendTCP(new InfoMessage("Hello "+login.getUserName()));
					try {
						Thread.sleep(2000);
					} catch (InterruptedException e) {
						e.printStackTrace();
					}
					return;
				}
				
				if (object instanceof ChatMessage) {
				    ChatMessage chatMessage = (ChatMessage)object;

				    chatMessage.setId(messageCounter.getAndIncrement());

				    System.out.println(chatMessage.getUser()+":"+chatMessage.getTxt());

				    sendToRoom(chatMessage);
				    return;
				}


				if (object instanceof WhoRequest) {
					ListUsers listUsers = new ListUsers(getAllUsers());
					connection.sendTCP(listUsers);
					return;
				}
				if(object instanceof CreateRoomRequest){
				    CreateRoomRequest req = (CreateRoomRequest)object;

				    roomMessages.putIfAbsent(req.getRoom(), new ArrayList<>());
				    roomUsers.putIfAbsent(req.getRoom(), ConcurrentHashMap.newKeySet());

				    connection.sendTCP(new InfoMessage("Room created: " + req.getRoom()));
				    return;
				}
				if(object instanceof JoinRoomRequest){

					   String room = ((JoinRoomRequest)object).getRoom();
					   String user = connectionUserMap.get(connection);

					   if(!roomUsers.containsKey(room)){
					       connection.sendTCP(new InfoMessage("Room does not exist"));
					       return;
					   }

					   roomUsers.get(room).add(user);

					   List<ChatMessage> list = roomMessages.get(room);

					   int start = Math.max(list.size() - 10, 0);

					   for(int i=start;i<list.size();i++){
					       connection.sendTCP(list.get(i));
					   }

					   connection.sendTCP(new InfoMessage("Joined room: " + room));
					   return;
				}
				if(object instanceof PrivateMessage){

					   PrivateMessage pm = (PrivateMessage)object;

					   Connection conn = userConnectionMap.get(pm.getTo());

					   if(conn != null && conn.isConnected()){
					       conn.sendTCP(pm);
					   }

					   return;
				}
				if(object instanceof EditMessageRequest){
				    EditMessageRequest req = (EditMessageRequest)object;

				    for(List<ChatMessage> list : roomMessages.values()){
				        List<ChatMessage> copy = new ArrayList<>(list); 
				        for(ChatMessage msg : copy){
				            if(msg.getId() == req.getId()){
				                msg.setTxt(req.getNewTxt());
				                System.out.println("[EDIT] " + msg.getUser() + ": " + msg.getTxt());
				                sendToRoom(msg); 
				            }
				        }
				    }
				    return;
				}
				if (object instanceof HistoryRequest) {
				    HistoryRequest req = (HistoryRequest)object;
				    List<ChatMessage> messages = roomMessages.get(req.room);
				    if (messages != null) {
				        int start = Math.max(messages.size() - req.offset - 10, 0);
				        int end = Math.max(messages.size() - req.offset, 0);
				        for (int i = start; i < end; i++) {
				            connection.sendTCP(messages.get(i));
				        }
				    }
				}
				if (object instanceof RoomListRequest) {
				    RoomListRequest req = (RoomListRequest)object;
				    List<String> rooms = new ArrayList<>(roomUsers.keySet());
				    connection.sendTCP(new RoomListResponse(rooms));
				    return;
				}
				
				if(object instanceof MulticastMessage){
				    MulticastMessage mm = (MulticastMessage)object;
				    System.out.println("[MULTICAST] " + mm.getFrom() + " - " + Arrays.toString(mm.getTo()) + " : " + mm.getTxt());
				    for(String user : mm.to){
				        Connection conn = userConnectionMap.get(user);
				        if(conn != null && conn.isConnected())
				            conn.sendTCP(mm);
				    }
				}
				if(object instanceof InviteUserRequest){
				    InviteUserRequest req = (InviteUserRequest)object;
				    Connection conn = userConnectionMap.get(req.toUser);
				    if(conn != null && conn.isConnected()){
				        conn.sendTCP(new InfoMessage("You are invited to join room: " + req.room));
				    } else {
				        connection.sendTCP(new InfoMessage(req.toUser + " is not connected."));
				    }
				}



			}
			
			public void disconnected(Connection connection) {
				String user = connectionUserMap.get(connection);
				 if(user != null){

				        for(Set<String> users : roomUsers.values()){
				            users.remove(user);
				        }

				        userConnectionMap.remove(user);
				        connectionUserMap.remove(connection);

				        showTextToAll(user + " has disconnected!", connection);
				    }
			}
		});
	}
	
	String[] getAllUsers() {
		String[] users = new String[userConnectionMap.size()];
		int i=0;
		for (String user: userConnectionMap.keySet()) {
			users[i] = user;
			i++;
		}
		
		return users;
	}
	void newUserLogged(Login loginMessage, Connection conn) {

	    String user = loginMessage.getUserName();

	    userConnectionMap.put(user, conn);
	    connectionUserMap.put(conn, user);

	    roomUsers.get("GLOBAL").add(user);

	    showTextToAll("User "+user+" has connected!", conn);
	}

	private void broadcastChatMessage(ChatMessage message, Connection exception) {
		for (Connection conn: userConnectionMap.values()) {
			if (conn.isConnected() && conn != exception)
				conn.sendTCP(message);
		}
	}
	private void sendToRoom(ChatMessage message){

		   List<ChatMessage> messages = roomMessages.get(message.getRoom());

		   if(messages == null)
		       return;

		   messages.add(message);

		   for(String user : roomUsers.get(message.getRoom())){
		       Connection conn = userConnectionMap.get(user);

		       if(conn != null && conn.isConnected())
		           conn.sendTCP(message);
		   }
		}

	private void showTextToAll(String txt, Connection exception) {
		System.out.println(txt);
		for (Connection conn: userConnectionMap.values()) {
			if (conn.isConnected() && conn != exception)
				conn.sendTCP(new InfoMessage(txt));
		}
	}
	public void start() throws IOException {
		server.start();
		server.bind(portNumber);
		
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
	@Override
	public void run() {
		running = true;
		
		while(running) {
			try {
				Thread.sleep(5000);
			} catch (InterruptedException e) {
				e.printStackTrace();
			}
		}
	}
	
	
	public static void main(String[] args) {
		
		if (args.length != 1) {
	        System.err.println("Usage: java -jar chatServer.jar <port number>");
	        System.out.println("Recommended port number is 54555");
	        System.exit(1);
	   }
	    
	   int portNumber = Integer.parseInt(args[0]);
	   try { 
		   ChatServer chatServer = new ChatServer(portNumber);
	   	   chatServer.start();
	   
			chatServer.thread.join();
	   } catch (InterruptedException e) {
			e.printStackTrace();
	   } catch (IOException e) {
		e.printStackTrace();
	   }
	}
	
   
   
}

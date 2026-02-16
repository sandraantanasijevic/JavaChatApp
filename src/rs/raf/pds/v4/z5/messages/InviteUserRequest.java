package rs.raf.pds.v4.z5.messages;

public class InviteUserRequest {

	 public String room;
	    public String toUser;

	    public InviteUserRequest() {}

	    public InviteUserRequest(String room, String toUser){
	        this.room = room;
	        this.toUser = toUser;
	    }
}

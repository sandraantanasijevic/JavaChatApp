package rs.raf.pds.v4.z5.messages;

public class CreateRoomRequest {

	String room;

    protected CreateRoomRequest(){}

    public CreateRoomRequest(String room){
        this.room = room;
    }

    public String getRoom(){
        return room;
    }
}

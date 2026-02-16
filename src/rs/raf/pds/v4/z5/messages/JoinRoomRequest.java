package rs.raf.pds.v4.z5.messages;

public class JoinRoomRequest {


    String room;

    protected JoinRoomRequest(){}

    public JoinRoomRequest(String room){
        this.room = room;
    }

    public String getRoom(){
        return room;
    }
}

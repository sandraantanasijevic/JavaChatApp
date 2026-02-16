package rs.raf.pds.v4.z5.messages;

public class HistoryRequest {

	public String room;
    public int offset; 
    
    public HistoryRequest() {}

    public HistoryRequest(String room, int offset) {
        this.room = room;
        this.offset = offset;
    }
}

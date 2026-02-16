package rs.raf.pds.v4.z5.messages;

public class PrivateMessage {

	String from;
    String to;
    String txt;

    protected PrivateMessage(){}

    public PrivateMessage(String from, String to, String txt){
        this.from = from;
        this.to = to;
        this.txt = txt;
    }

    public String getFrom(){ return from; }
    public String getTo(){ return to; }
    public String getTxt(){ return txt; }
}

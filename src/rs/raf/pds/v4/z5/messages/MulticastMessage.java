package rs.raf.pds.v4.z5.messages;

public class MulticastMessage {

	public String from;
    public String txt;
    public String[] to;

    public MulticastMessage() {}

    public MulticastMessage(String from, String txt, String[] to) {
        this.from = from;
        this.txt = txt;
        this.to = to;
    }
    public String getFrom() {
        return from;
    }

    public String getTxt() {
        return txt;
    }

    public String[] getTo() {
        return to;
    }

}

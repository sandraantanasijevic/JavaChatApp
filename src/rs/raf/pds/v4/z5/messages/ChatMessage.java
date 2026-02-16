package rs.raf.pds.v4.z5.messages;

public class ChatMessage {

    long id;
    String user;
    String txt;
    String room;
    Long replyTo;
    boolean edited = false;

    protected ChatMessage(){}

    public ChatMessage(String user, String txt, String room){
        this.user = user;
        this.txt = txt;
        this.room = room;
    }


    public long getId() { return id; }
    public String getUser() { return user; }
    public String getTxt() { return txt; }
    public String getRoom() { return room; }
    public Long getReplyTo() { return replyTo; }
    public boolean isEdited() { return edited; }

    public void setTxt(String txt){
        this.txt = txt;
        this.edited = true;
    }

    public void setReplyTo(Long replyTo){
        this.replyTo = replyTo;
    }
    public void setId(long id){
        this.id = id;
    }

}


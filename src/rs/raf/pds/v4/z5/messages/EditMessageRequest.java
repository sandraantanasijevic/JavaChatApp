package rs.raf.pds.v4.z5.messages;

public class EditMessageRequest {

	 long id;
	    String newTxt;

	    protected EditMessageRequest(){}

	    public EditMessageRequest(long id, String newTxt){
	        this.id = id;
	        this.newTxt = newTxt;
	    }

	    public long getId(){ return id; }
	    public String getNewTxt(){ return newTxt; }
}

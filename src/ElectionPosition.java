// Project authors: Ange Maxime and Mbemba
// Represents one position to fill within an election.
public class ElectionPosition {
    private String id;
    private Election election;
    private String name;
    // Initializes the fields of this new object.
    public ElectionPosition(String id, Election election, String name) {
        this.id = id;
        this.election = election;
        this.name = name;
    }
    // Getters give other classes access to the private field values.
    public String getId() { return id; }
    public Election getElection() { return election; }
    public String getName() { return name; }
}

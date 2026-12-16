import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Holds the innovation ideas: add, get and remove. */
public class IdeaManager {
    private final List<InovationIdea> ideas = new ArrayList<>();

    /** Creates a new "Submitted" idea. Throws InvalidInputException if title or description is empty. */
    public InovationIdea addIdea(String title, String description) {
        return addIdea(title, description, "Submitted");
    }

    public InovationIdea addIdea(String title, String description, String status) {
        InovationIdea idea = new InovationIdea(title, description, status);
        ideas.add(idea);
        return idea;
    }

    /** Returns the idea at the index, or throws InvalidInputException if there is none. */
    public InovationIdea getIdea(int index) {
        checkIndex(index);
        return ideas.get(index);
    }

    public List<InovationIdea> getIdeas() {
        return Collections.unmodifiableList(ideas);
    }

    public InovationIdea removeIdea(int index) {
        checkIndex(index);
        return ideas.remove(index);
    }

    /** Replaces all ideas with the given ones. */
    public void setIdeas(List<InovationIdea> newIdeas) {
        ideas.clear();
        ideas.addAll(newIdeas);
    }

    public int size() {
        return ideas.size();
    }

    private void checkIndex(int index) {
        if (index < 0 || index >= ideas.size()) {
            throw new InvalidInputException("No idea at position " + (index + 1));
        }
    }
}

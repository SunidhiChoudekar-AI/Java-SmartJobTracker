import com.jobtracker.dao.DatabaseManager;

public class InitDbCheck {
    public static void main(String[] args) {
        DatabaseManager.getInstance().initialize();
    }
}

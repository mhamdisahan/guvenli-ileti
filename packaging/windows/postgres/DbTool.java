import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

class DbTool {
    public static void main(String[] args) throws Exception {
        String server = "jdbc:postgresql://127.0.0.1:" + args[0] + "/";
        String password = Files.readString(Path.of(args[1])).trim();
        boolean initialize = args[2].equals("init");
        if (initialize) {
            try (Connection connection = DriverManager.getConnection(server + "postgres", "guvenli_ileti", password);
                 Statement sql = connection.createStatement();
                 var rows = sql.executeQuery("SELECT 1 FROM pg_database WHERE datname = 'guvenli_ileti'")) {
                if (!rows.next()) {
                    sql.execute("CREATE DATABASE guvenli_ileti");
                }
            }
        }
        try (Connection connection = DriverManager.getConnection(server + "guvenli_ileti", "guvenli_ileti", password);
             Statement sql = connection.createStatement()) {
            connection.setAutoCommit(false);
            try {
                sql.execute(Files.readString(Path.of(args[3])));
                if (initialize) {
                    connection.commit();
                } else {
                    connection.rollback();
                    System.out.println("PASS: schema, version, UUID, BYTEA, message CRUD and SMS outbox");
                }
            } catch (IOException | SQLException error) {
                connection.rollback();
                throw error;
            }
        }
    }
}

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.InetSocketAddress;

public class Main {

    public static void main(String[] args) {

        // Default port used by Redis
        int port = 6379;

        // Create a server socket and automatically close it
        // when the try block ends
        try (ServerSocket serverSocket = new ServerSocket()) {

            // Allow the server to reuse its address
            serverSocket.setReuseAddress(true);

            // Bind the server to port 6379
            serverSocket.bind(new InetSocketAddress(port));

            // Keep accepting new clients continuously
            while (true) {

                // Wait for a new client to connect
                Socket clientSocket = serverSocket.accept();

                // Create and start a new thread for this client
                new Thread(() -> handleClient(clientSocket)).start();
            }

        } catch (IOException e) {

            // Print the error if something goes wrong
            System.out.println("IOException: " + e.getMessage());
        }
    }

    // Method responsible for handling an individual client
    public static void handleClient(Socket clientSocket) {

        // Automatically close the socket when finished
        try (clientSocket) {

            // Receive data from the client
            InputStream in = clientSocket.getInputStream();

            // Send data to the client
            OutputStream out = clientSocket.getOutputStream();

            // Temporary storage for incoming data
            byte[] buffer = new byte[1024];

            // Keep reading until the input stream ends
            while (in.read(buffer) != -1) {

                // Send a PONG response to the client
                out.write("+PONG\r\n".getBytes());

                // Flush any buffered outgoing data
                out.flush();
            }

        } catch (IOException e) {

            // Handle communication errors
            System.out.println("IOException: " + e.getMessage());
        }
    }
}
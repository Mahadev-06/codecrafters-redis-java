import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.BufferedInputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

public class Main {

    public static void main(String[] args) {

        // Default port used by Redis
        int port = 6379;

        // Create the server socket
        try (ServerSocket serverSocket = new ServerSocket()) {

            // Allow address reuse when restarting the server
            serverSocket.setReuseAddress(true);

            // Start listening on port 6379
            serverSocket.bind(new InetSocketAddress(port));

            // Keep accepting new clients
            while (true) {

                // Wait for a client to connect
                Socket clientSocket = serverSocket.accept();

                // Create a separate thread for each client
                new Thread(() -> handleClient(clientSocket)).start();
            }

        } catch (IOException e) {
            System.out.println("IOException: " + e.getMessage());
        }
    }

    // Handle requests from an individual client
    public static void handleClient(Socket clientSocket) {

        // Automatically close the socket when finished
        try (clientSocket) {

            // Receive data efficiently from the client
            InputStream in = new BufferedInputStream(
                clientSocket.getInputStream()
            );

            // Send data to the client
            OutputStream out = clientSocket.getOutputStream();

            // Keep receiving commands from this client
            while (true) {

                // Parse the incoming Redis command
                byte[][] parts = parseRESP(in);

                // Stop if the client has disconnected
                if (parts == null) {
                    break;
                }

                // Extract the command name
                String command = new String(
                    parts[0], StandardCharsets.UTF_8
                );

                // Check if the command is PING
                if (command.equalsIgnoreCase("PING")) {

                    out.write("+PONG\r\n".getBytes(
                        StandardCharsets.UTF_8
                    ));
                }

                // Check if the command is ECHO
                else if (command.equalsIgnoreCase("ECHO")
                         && parts.length == 2) {

                    // Extract the argument
                    byte[] argument = parts[1];

                    // Send the argument as a bulk string
                    out.write(("$" + argument.length + "\r\n")
                        .getBytes(StandardCharsets.UTF_8));

                    out.write(argument);

                    out.write("\r\n".getBytes(
                        StandardCharsets.UTF_8
                    ));
                }

                // Handle unsupported or invalid commands
                else {

                    out.write("-ERR invalid or unknown command\r\n"
                        .getBytes(StandardCharsets.UTF_8));
                }

                // Flush any buffered outgoing data
                out.flush();
            }

        } catch (IOException e) {
            System.out.println("IOException: " + e.getMessage());
        }
    }

    // Read one complete line ending with \r\n
    public static String readLine(InputStream in)
            throws IOException {

        // Used to build the line character by character
        StringBuilder line = new StringBuilder();

        int ch;

        // Read one byte at a time
        while ((ch = in.read()) != -1) {

            // Check for the end of a line
            if (ch == '\r') {

                // The next byte must be \n
                if (in.read() != '\n') {
                    throw new IOException("Invalid line ending");
                }

                // Return the completed line
                return line.toString();
            }

            // Add the character to the line
            line.append((char) ch);
        }

        // No more data means the client disconnected
        if (line.length() == 0) {
            return null;
        }

        throw new IOException("Incomplete RESP line");
    }

    // Convert incoming RESP data into an array of arguments
    public static byte[][] parseRESP(InputStream in)
            throws IOException {

        // Read the first line, for example: *2
        String firstLine = readLine(in);

        // Check if the client disconnected
        if (firstLine == null) {
            return null;
        }

        // Check whether the request is a RESP array
        if (!firstLine.startsWith("*")) {
            throw new IOException("Invalid RESP array");
        }

        // Remove * and convert the remaining number to int
        int count = parseNumber(firstLine.substring(1));

        if (count <= 0) {
            throw new IOException("Invalid array size");
        }

        // Create an array to store the command and arguments
        byte[][] parts = new byte[count][];

        // Read every element inside the RESP array
        for (int i = 0; i < count; i++) {

            // Read the length line, for example: $4
            String lengthLine = readLine(in);

            if (lengthLine == null
                    || !lengthLine.startsWith("$")) {
                throw new IOException("Invalid bulk string");
            }

            // Remove $ and extract the number of bytes
            int length = parseNumber(lengthLine.substring(1));

            if (length < 0) {
                throw new IOException("Invalid string length");
            }

            // Read exactly the required number of bytes
            byte[] data = in.readNBytes(length);

            // Check whether the complete string was received
            if (data.length != length) {
                throw new IOException("Incomplete bulk string");
            }

            // Read and check the ending \r\n
            if (in.read() != '\r' || in.read() != '\n') {
                throw new IOException("Invalid string ending");
            }

            // Store the received element
            parts[i] = data;
        }

        // Return the extracted command and arguments
        return parts;
    }

    // Safely convert a string into an integer
    public static int parseNumber(String text)
            throws IOException {

        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException e) {
            throw new IOException("Invalid RESP number", e);
        }
    }
}
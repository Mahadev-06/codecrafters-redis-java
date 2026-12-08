import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.InetSocketAddress;

public class Main{
  public static void main(String[] args){

     // Default port used by Redis
    int port = 6379;

    // Create a server socket and automatically close it
    // when the try block ends
    try(ServerSocket serverSocket = new ServerSocket()){

      // Allow the server to reuse its address
      serverSocket.setReuseAddress(true);

      // Bind the server to port 6379
      serverSocket.bind(new InetSocketAddress(port));

      while(true){
        Socket clientSocket = serverSocket.accept();

        new Thread(() -> handleClient(clientSocket)).start();
      }
    }catch(IOException e){
      System.out.println("IOException: " + e.getMessage());
    }
  }

  public static void handleClient(socket clientSocket){

    try(clientSocket){
      InputStream in = clientSocket.getInputStream();

      OutputStream out = clientSocket.getOutputStream();

      byte[] buffer = new byte[1024];

      while(in.read(buffer) != -1){
        out.write("+PONG\r\n".getBytes());
        out.flush();
      }
    }catch(IOException e){
      System.out.println("IOException: " + e.getMessage());
    }
  }

}
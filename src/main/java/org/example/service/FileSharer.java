package org.example.service;

import org.example.utils.UploadUtils;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.HashMap;

public class FileSharer {

    private HashMap<Integer,String> availableFiles = new HashMap<>(); //stores port number and file.

    public FileSharer()
    {
        availableFiles = new HashMap<>();
    }

    public int offerFile(String filePath)
    {
        int port;
        while(true)
        {
            port = UploadUtils.GenerateCode();
            //if port empty then give assign the port to the file
            if(!availableFiles.containsKey(port))
            {
                availableFiles.put(port,filePath);
                return port;
            }
        }
    }

    public void startFileServer(int port)
    {
        String filePath = availableFiles.get(port);
        if(filePath == null)
        {
            System.out.println("No file is associated with the port " + port);
            return;
        }

        try(ServerSocket serverSocket = new ServerSocket(port))
        {
            System.out.print("Serving File" + new File(filePath).getName() + "on port "+port);
            Socket clientSocket = serverSocket.accept();
            System.out.print("Client connection: "+clientSocket.getInetAddress());
            new Thread(new FileSenderHandler(clientSocket,filePath)).start();
        }
        catch(IOException e)
        {
            System.err.println("Error handling file server on port "+port);
        }
    }

    private static class FileSenderHandler implements Runnable
    {
        private final Socket clientSocket;
        private final String filePath;

        public FileSenderHandler(Socket clientSocket, String filePath)
        {
            this.clientSocket = clientSocket;
            this.filePath = filePath;
        }

        @Override
        public void run()
        {
            try(FileInputStream fileInputStream = new FileInputStream(filePath))
            {
                OutputStream oos = clientSocket.getOutputStream(); //Output stream sending to server (header+filename)
                String fileName = new File(filePath).getName();
                String header = "Filename: " +fileName+"\n";
                oos.write(header.getBytes());

                byte[] buffer = new byte[4096];
                int byteRead;
                while((byteRead = fileInputStream.read(buffer)) != -1)
                {
                    oos.write(buffer, 0, byteRead); //read the buffer of 4096 bytes and then length read and then send.
                }
                System.out.println("File Name: "+fileName+" sent to "+clientSocket.getInetAddress());

            } catch (Exception e) {
                System.err.println("Error while sending the file to client " + e.getMessage());
            } finally
            {
                try{
                    clientSocket.close();
                }catch(IOException e)
                {
                    System.err.println("Error while closing client socket " + e.getMessage());
                }
            }
        }
    }
}

/*
If someone wants to send the file. He will do the following steps:
1. make sure client socket is opened on that port.
2. Client will make sure that request will go to server handler (sends header and file name).
3. This goes to the file sharer.

In file Sharer:
1. Open the client socket.
2. Filepath is set to the port that is being used.
3. Offer the file on the port.

When someone is ready to download the file:
1. Start the fileServer.
2. this fileserver ensures that I am sending all the bites through a different thread to that API.

basically it goes from client -> server -> file sharer (multiple sockets between server and filesharer)

 */

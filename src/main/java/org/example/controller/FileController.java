package org.example.controller;

import com.sun.net.httpserver.Headers;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import org.apache.commons.io.IOUtils;
import org.example.service.FileSharer;

import java.io.*;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

//Exceutor service will be the one getting all the client requests for download. It will connect it to prebuilt threads present in it.
//Then it will ask the file sharer fot the files. The filesharer will return the files to the threads.

public class FileController {

    private final FileSharer fileSharer;
    private final HttpServer server;
    private final String uploadDir;
    private final ExecutorService executorService;
    //client->server(tempdir)    when client requests the server, the server stores the file in a temp dir

    public FileController(int port) throws IOException {
        this.fileSharer = new FileSharer();
        this.server = HttpServer.create(new InetSocketAddress(port),0);
        this.uploadDir = System.getProperty("java.io.tmpdir")+ File.separator+ "peerlink-uploads";
        this.executorService = Executors.newFixedThreadPool(10);

        File uploadDirFile = new File(uploadDir);

        if(!uploadDirFile.exists())
        {
            uploadDirFile.mkdirs();
        }

        server.createContext("/upload", new UploadHandler());
        server.createContext("/download", new DownloadHandler());
        server.setExecutor(executorService);
    }

    public void start()
    {
        server.start();
        System.out.println("Server started on port "+server.getAddress().getPort());
    }

    public void stop()
    {
        server.stop(0);
        executorService.shutdown();
        System.out.println("Server stopped on port "+server.getAddress().getPort());
    }

    private class UploadHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            System.out.println("UploadHandler received request: " + exchange.getRequestMethod() + " " + exchange.getRequestURI());
            
            Headers headers = exchange.getResponseHeaders();
            headers.add("Access-Control-Allow-Origin", "*");
            headers.add("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
            headers.add("Access-Control-Allow-Headers", "Content-Type, Authorization");

            if(exchange.getRequestMethod().equalsIgnoreCase("OPTIONS"))
            {
                System.out.println("Handling OPTIONS request");
                exchange.sendResponseHeaders(204, -1);
                return;
            }

            if(!exchange.getRequestMethod().equalsIgnoreCase("POST"))
            {
                System.out.println("Invalid method: " + exchange.getRequestMethod());
                String response = "Method not supported";
                exchange.sendResponseHeaders(405, response.getBytes().length);
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(response.getBytes());
                }
                return;
            }
            
            System.out.println("Processing POST request");

            Headers requestHeaders = exchange.getRequestHeaders();
            String contentType =  requestHeaders.getFirst("Content-Type");

            if(contentType == null || !contentType.startsWith("multipart/form-data"))
            {
                String response = "Bad Request: Content-Type must be multipart/form-data";
                exchange.sendResponseHeaders(405, response.getBytes().length);
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(response.getBytes());
                }
                return;
            }
            try
            {
                String boundary = contentType.substring(contentType.indexOf("boundary=")+9);
                ByteArrayOutputStream baos = new ByteArrayOutputStream();

                IOUtils.copy(exchange.getRequestBody(),baos);
                byte[] requestData = baos.toByteArray();

                Multiparser parser = new Multiparser(requestData, boundary);
                Multiparser.ParseResult result = parser.parse();

                if(result==null)
                {
                    String response = "Bad Request: Could not parse file content";
                    exchange.sendResponseHeaders(405, response.getBytes().length);
                    try(OutputStream os = exchange.getResponseBody()) {
                        os.write(response.getBytes());
                    }
                    return;
                }

                String fileName = result.fileName;
                if(fileName==null || fileName.trim().isEmpty())
                {
                    fileName = "unnamed-file";
                }
                String uniqueFileName = UUID.randomUUID().toString()+"_"+new File(fileName).getName();
                String filePath = uploadDir + File.separator + uniqueFileName;

                try(FileOutputStream fos = new FileOutputStream(filePath)) {
                    fos.write(result.fileContent);
                }
                int port = fileSharer.offerFile(filePath);
                new Thread(()->fileSharer.startFileServer(port)).start();
                String jsonResponse = "{\"port\": "+port+"}";

                headers.add("Content-Type", "application/json");
                exchange.sendResponseHeaders(200, jsonResponse.getBytes().length);
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(jsonResponse.getBytes());
                }


            }catch (Exception e)
            {
                System.err.println("Error processing file upload: "+e.getMessage());
                String response = "Server Error: "+e.getMessage();
                exchange.sendResponseHeaders(500, response.getBytes().length);

                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(response.getBytes());
                }
            }
        }
    }

    private class Multiparser {
        private final byte[] data;
        private final String boundary;

        public Multiparser(byte[] data, String boundary) {
            this.data = data;
            this.boundary = boundary;
        }

        public ParseResult parse() {
            try {
                String dataAsString = new String(data);
                String filenameMarker = "filename=\"";
                int filenamestart = dataAsString.indexOf(filenameMarker);

                if (filenamestart == -1) return null;
                filenamestart += filenameMarker.length();

                int filenameend = dataAsString.indexOf("\"", filenamestart);
                String fileName = dataAsString.substring(filenamestart, filenameend);

                String contentTypeMarker = "Content-Type: ";
                int contentTypestart = dataAsString.indexOf(contentTypeMarker, filenameend);

                String contentType = "application/octet-stream";
                if (contentTypestart != -1) {
                    contentTypestart += contentTypeMarker.length();
                    int contentTypeEnd = dataAsString.indexOf("\r\n", contentTypestart);
                    contentType = dataAsString.substring(contentTypestart, contentTypeEnd);
                }

                String headerEndMarker = "\r\n\r\n";
                int headerEnd = dataAsString.indexOf(headerEndMarker);

                if (headerEnd == -1) return null;
                int contentStart = headerEnd + headerEndMarker.length();

                byte[] boundaryBytes = ("\r\n--" + boundary).getBytes();
                int contentEnd = findSequence(data, boundaryBytes, contentStart);
                if (contentEnd == -1) {
                    boundaryBytes = ("\r\n--" + boundary).getBytes();
                    contentEnd = findSequence(data, boundaryBytes, contentStart);
                }
                if (contentEnd == -1 || contentEnd <= contentStart) return null;

                byte[] fileContent = new byte[contentEnd - contentStart];
                System.arraycopy(data, contentStart, fileContent, 0, fileContent.length);
                return new ParseResult(fileName, fileContent, contentType);


            } catch (Exception e) {
                System.out.println("Error parsing multipart data" + e.getMessage());
                return null;
            }

        }

        public static class ParseResult {
            public final String fileName;
            public final byte[] fileContent;
            public final String contentType;

            public ParseResult(String fileName, byte[] fileContent, String contentType) {
                this.fileName = fileName;
                this.fileContent = fileContent;
                this.contentType = contentType;
            }
        }

        private static int findSequence(byte[] data, byte[] sequence, int startPos) {
            outer:
            for (int i = startPos; i <= data.length - sequence.length; i++) {
                for (int j = 0; j < sequence.length; j++) {
                    if (data[i + j] != sequence[j]) {
                        continue outer;
                    }
                }
                return i;
            }
            return -1;
        }
    }

    private class DownloadHandler implements HttpHandler
    {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            Headers headers = exchange.getResponseHeaders();
            headers.add("Access-Control-Allow-Origin", "*");
            headers.add("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
            headers.add("Access-Control-Allow-Headers", "Content-Type, Authorization");

            if(exchange.getRequestMethod().equalsIgnoreCase("OPTIONS"))
            {
                exchange.sendResponseHeaders(204, -1);
                return;
            }

            if(!exchange.getRequestMethod().equalsIgnoreCase("GET"))
            {
                String response = "Method not allowed";
                exchange.sendResponseHeaders(405, response.getBytes().length);
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(response.getBytes());
                }
                return;
            }

            String path =  exchange.getRequestURI().getPath();
            String portStr = path.substring(path.lastIndexOf('/')+1);
            try
            {
                int port = Integer.parseInt(portStr);

                try(Socket socket = new Socket("localhost",port))
                {
                    InputStream socketInput = socket.getInputStream();
                    File tempFile = File.createTempFile("download-", ".tmp");
                    String fileName = "download-file";
                    try(FileOutputStream fos = new FileOutputStream(tempFile)) {
                        byte[] buffer = new byte[4096];
                        int byteRead;
                        ByteArrayOutputStream headerBaos = new ByteArrayOutputStream();
                        int b;
                        while ((b = socketInput.read()) != -1) {
                            if (b == '\n') break;
                            headerBaos.write(b);
                        }

                        String header = headerBaos.toString().trim();
                        if (header.startsWith("Filename: ")) {
                            fileName = header.substring("Filename: ".length());
                        }
                        while ((byteRead = socketInput.read(buffer)) != -1) {
                            fos.write(buffer, 0, byteRead);
                        }
                    }

                    headers.add("Content-Disposition","attachment; filename=\"" + fileName+"\"");
                    headers.add("Content-Type","application/octet-stream");
                    exchange.sendResponseHeaders(200, tempFile.length());
                    try(OutputStream os = exchange.getResponseBody();
                        FileInputStream fis = new FileInputStream(tempFile)) {
                        byte[] buffer = new byte[4096];
                        int bytesRead;
                        while((bytesRead = fis.read(buffer))!=-1)
                        {
                            os.write(buffer, 0, bytesRead);
                        }
                    }

                    tempFile.delete();

                }

            }catch (Exception e)
            {
                System.out.println("Error downloading file" + e.getMessage());
                String response = "Error downloading file" + e.getMessage();
                headers.add("Content-Type","text/plain");
                exchange.sendResponseHeaders(400, response.getBytes().length);

                try(OutputStream os = exchange.getResponseBody()) {
                    os.write(response.getBytes());
                }
            }
        }
    }

}

package org.example;

import org.example.controller.FileController;

public class Main {
    public static void main(String[] args) {
        try {
            FileController fileController = new FileController(8081);
            fileController.start();
            System.out.println("Peerlink started on port 8081");
            System.out.println("UI available at http://localhost:3000");
            Runtime.getRuntime().addShutdownHook(
                    new Thread(
                            ()-> {
                                System.out.println("Shutting down");
                                fileController.stop();
                            }
                    )
            );

            System.out.println("Press enter to stop");
            System.in.read();  //Stops the server if someone presses enter.

        }catch (Exception e){
            System.err.println("Failed to start the port at 8081");
            e.printStackTrace();
        }
    }
}
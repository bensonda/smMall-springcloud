package com.hm.item;

import org.springframework.boot.test.context.SpringBootTest;

import java.io.*;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.channels.ServerSocketChannel;
import java.nio.channels.SocketChannel;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

@SpringBootTest
public class IOTest {

//    public static void main(String[] args){
//
//        try {
//            ServerSocket serverSocket = new ServerSocket(30747);
//            Socket socket = serverSocket.accept();
//            BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(socket.getInputStream()));
//            String readLine = bufferedReader.readLine();
//            System.out.println(readLine);
//
////            PrintWriter printWriter = new PrintWriter(socket.getOutputStream());
////
////            printWriter.write("test Io stream");
////            printWriter.flush();
//
//            if (Objects.equals(readLine, "end"))  {
//                bufferedReader.close();
////                printWriter.close();
//                socket.close();
//                serverSocket.close();
//            }
//
//        } catch (IOException e) {
//            throw new RuntimeException(e);
//        }
//    }
    public static void fileTo(ServerSocket serverSocket,String addr) throws IOException {
        Socket socket = serverSocket.accept();
        BufferedInputStream inputStream = new BufferedInputStream(new FileInputStream(addr));
        BufferedOutputStream outputStream = new BufferedOutputStream(socket.getOutputStream());
        byte[] bytes = new byte[8192000];//2048
        int len ;
        while ((len=inputStream.read(bytes))!=-1){
            outputStream.write(bytes,0,len);
            outputStream.flush();
        }
        inputStream.close();
        outputStream.close();
    }

    public static void fileToChannel(ServerSocketChannel serverSocketChannel,String addr) throws IOException {
        SocketChannel socketChannel = serverSocketChannel.accept();
        ByteBuffer byteBuffer = ByteBuffer.allocate(8192000);//2048
//            FileChannel fileChannel = new FileInputStream(addr).getChannel();
        FileChannel fileChannel = FileChannel.open(Path.of(addr), StandardOpenOption.READ);
        while ((fileChannel.read(byteBuffer))!=-1){
                byteBuffer.flip();
//                System.out.println(byteBuffer.remaining());
                socketChannel.write(byteBuffer);
                byteBuffer.clear();
            }

            fileChannel.close();
            socketChannel.close();

    }

    public static void fileToChannelMap(ServerSocketChannel serverSocketChannel,String addr) throws IOException {
        SocketChannel socketChannel = serverSocketChannel.accept();
        FileChannel fileChannel = FileChannel.open(Path.of(addr), StandardOpenOption.READ);
        long begins=0;
        long size = fileChannel.size();
        while (0 < size) {
            long count = fileChannel.transferTo(begins, size, socketChannel);
            if (count>0){
                begins+=count;
                size-=count;
                System.out.println(count);
            }
        }
        fileChannel.close();
        socketChannel.close();
    }


    public static void main(String[] args) throws IOException {
        ServerSocketChannel serverSocketChannel = ServerSocketChannel.open();
        serverSocketChannel.socket().bind(new InetSocketAddress(30748));
//        serverSocketChannel.configureBlocking(false);
        ServerSocket serverSocket = new ServerSocket( 30747);
        try {
            Socket socket = serverSocket.accept();
            BufferedReader reader = new BufferedReader(new InputStreamReader(socket.getInputStream()));
            String addr = reader.readLine();
            reader.close();
            socket.close();

//            fileTo(serverSocket,addr);
//            fileToChannel(serverSocketChannel,addr);
            fileToChannelMap(serverSocketChannel,addr);

            serverSocket.close();
            serverSocketChannel.close();

        } catch (IOException e) {
            throw new RuntimeException(e);
        }
    }


}

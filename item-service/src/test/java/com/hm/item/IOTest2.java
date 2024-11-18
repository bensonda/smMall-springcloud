package com.hm.item;

import org.springframework.boot.test.context.SpringBootTest;

import java.io.*;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.channels.SocketChannel;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.text.SimpleDateFormat;
import java.util.Date;

@SpringBootTest
public class IOTest2 {

//    public static void main(String[] args){
//        try {
//            Socket socket = new Socket("127.0.0.1", 30747);
//
//            PrintWriter printWriter = new PrintWriter(socket.getOutputStream());
//            printWriter.write("testgygu");
//            printWriter.flush();
//
//
////            BufferedReader bufferedReader = new BufferedReader(new InputStreamReader(socket.getInputStream()));
////            String read = bufferedReader.readLine();
////            System.out.println(read);
//
//            printWriter.write("end");
//            printWriter.flush();
//
////            bufferedReader.close();
//            printWriter.close();
//            socket.close();
//
//        } catch (IOException e) {
//            throw new RuntimeException(e);
//        }
//
//    }
    public static void FileIn() throws IOException {
        Socket socket = new Socket("127.0.0.1", 30747);
        String addr_to = "D:\\test.mp4";
        BufferedInputStream inputStream = new BufferedInputStream(socket.getInputStream());
        BufferedOutputStream outputStream = new BufferedOutputStream(new FileOutputStream(addr_to));
        byte[] bytes = new byte[8192000];//2048
        int len ;
        while((len=inputStream.read(bytes))!=-1){
            outputStream.write(bytes,0,len);
            outputStream.flush();
        }

        inputStream.close();
        outputStream.close();
        socket.close();
    }

    public static void FileInChannel() throws IOException {
        SocketChannel socketChannel = SocketChannel.open();
        socketChannel.connect(new InetSocketAddress("127.0.0.1", 30748));
        ByteBuffer byteBuffer = ByteBuffer.allocate(8192000);//2048
        String addr_to = "D:\\test.mp4";
//        FileChannel channel = new FileOutputStream(addr_to).getChannel();
        FileChannel channel = FileChannel.open(Path.of(addr_to), StandardOpenOption.CREATE,StandardOpenOption.WRITE);
        while (socketChannel.read(byteBuffer) !=-1){
            byteBuffer.flip();
            channel.write(byteBuffer);
            byteBuffer.clear();
        }

        channel.close();
        socketChannel.close();
    }

    public static void FileInChannelMao() throws IOException{
        SocketChannel socketChannel = SocketChannel.open();
        socketChannel.connect(new InetSocketAddress("127.0.0.1", 30748));
        String addr_to = "D:\\test.mp4";
        FileChannel channel = FileChannel.open(Path.of(addr_to), StandardOpenOption.CREATE,StandardOpenOption.WRITE);
        long begins=0;
        long size = 8192000; //8388608
        long l = -1;
        while (l!=0){
            l = channel.transferFrom(socketChannel, begins, size);
            if (l>0) {
                begins += l;
//                size += l;

            }
        }

        channel.close();
        socketChannel.close();
    }



    public static void main(String[] args) {
        Date date = new Date();
        long time = date.getTime();
        try {
            String addr = "F:\\Dm\\[DMG][Steins;Gate The Movie][1280x720][GB].mp4";
            Socket socket = new Socket("127.0.0.1", 30747);
            PrintWriter printWriter = new PrintWriter(socket.getOutputStream());
            printWriter.write(addr);
            printWriter.close();
            socket.close();
//            FileIn();
//            FileInChannel();
            FileInChannelMao();
        } catch (IOException e) {
            throw new RuntimeException(e);
        }finally {
            Date date1 = new Date();
            long time1 = date1.getTime();
            SimpleDateFormat simpleDateFormat = new SimpleDateFormat("ss.SSS");
            System.out.println(simpleDateFormat.format(time1-time)
            );
        }

    }

}

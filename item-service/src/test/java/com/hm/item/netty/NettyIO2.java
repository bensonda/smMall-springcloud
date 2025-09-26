package com.hm.item.netty;

import io.netty.bootstrap.Bootstrap;
import io.netty.channel.Channel;
import io.netty.channel.ChannelFuture;
import io.netty.channel.ChannelFutureListener;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.nio.NioSocketChannel;
import io.netty.handler.codec.string.StringEncoder;
import lombok.extern.slf4j.Slf4j;

import java.net.InetSocketAddress;
import java.util.Objects;
import java.util.Scanner;

@Slf4j
public class NettyIO2 {
    public static void main(String[] args) throws InterruptedException {


        NioEventLoopGroup group = new NioEventLoopGroup();
        ChannelFuture channelFuture = new Bootstrap()
                .group(group)
                .channel(NioSocketChannel.class)
                .handler(new ChannelInitializer<NioSocketChannel>() {
                    @Override
                    protected void initChannel(NioSocketChannel nioSocketChannel) throws Exception {
//                        nioSocketChannel.pipeline().addLast(new LoggingHandler(LogLevel.DEBUG));
                        nioSocketChannel.pipeline().addLast(new StringEncoder());
                    }
                })
                .connect(new InetSocketAddress("localhost", 8481));
//                .sync()
//                .channel();
//                .writeAndFlush(scanner.next());
        Channel channel = channelFuture.sync().channel();
        log.debug("{}",channel);

        new Thread(()->{
            Scanner scanner = new Scanner(System.in);
            while (true){
                String nextLine = scanner.nextLine();
                if(Objects.equals(nextLine, "q")){
                    channel.close();
                    break;
                }
                channel.writeAndFlush(nextLine);

            }
        },"client").start();

        ChannelFuture channelFuture1 = channel.closeFuture();

//        channelFuture1.sync();
//        log.debug("close");
        channelFuture1.addListener(new ChannelFutureListener() {

            @Override
            public void operationComplete(ChannelFuture channelFuture) throws Exception {
                log.debug("close(Listener)");
                group.shutdownGracefully();
            }
        });



//        ChannelFuture channelFuture = new Bootstrap()
//                .group(new NioEventLoopGroup())
//                .channel(NioSocketChannel.class)
//                .handler(new ChannelInitializer<NioSocketChannel>() {
//                    @Override
//                    protected void initChannel(NioSocketChannel nioSocketChannel) throws Exception {
//                        nioSocketChannel.pipeline().addLast(new StringEncoder());
//
//                    }
//                })
//                .connect(new InetSocketAddress("localhost", 8481));
//        channelFuture.addListener((ChannelFutureListener) channelFuture1 -> {
//            Channel channel = channelFuture1.channel();
//            log.debug("{}",channel);
//            channel.writeAndFlush("114");
//            System.out.println("");
//        });
    }
}

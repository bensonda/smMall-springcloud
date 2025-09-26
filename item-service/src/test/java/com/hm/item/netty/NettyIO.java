package com.hm.item.netty;

import io.netty.bootstrap.ServerBootstrap;
import io.netty.buffer.ByteBuf;
import io.netty.channel.*;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.nio.NioServerSocketChannel;
import io.netty.channel.socket.nio.NioSocketChannel;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.test.context.SpringBootTest;

import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutionException;

@SpringBootTest
@Slf4j
public class NettyIO {
    public static void main(String[] args) throws ExecutionException, InterruptedException {
        EventLoopGroup defaultEventLoopGroup = new DefaultEventLoopGroup(); // 任务 定时
        new ServerBootstrap()
                .group(new NioEventLoopGroup(),new NioEventLoopGroup())//  1 accept, 2 io 任务 定时任务
                .channel(NioServerSocketChannel.class)
                .childHandler(new ChannelInitializer<NioSocketChannel>() {
                    @Override
                    protected void initChannel(NioSocketChannel nioSocketChannel) throws Exception {
                        ChannelPipeline pipeline = nioSocketChannel.pipeline();//Inbound head-> handler1 -> handler2 -> tail

//                        pipeline.addLast(new StringDecoder());
                        pipeline.addLast("in_h1",new ChannelInboundHandlerAdapter(){
                            @Override
                            public void channelRead(ChannelHandlerContext ctx, Object msg) throws Exception {
//                                System.out.println(msg);

                                ByteBuf byteBuf = (ByteBuf) msg;
                                String string = byteBuf.toString(StandardCharsets.UTF_8);
                                log.debug(string);
                                super.channelRead(ctx,string);
                            }
                        });
                        pipeline.addLast(defaultEventLoopGroup,"d_handled",new ChannelInboundHandlerAdapter(){
                            @Override
                            public void channelRead(ChannelHandlerContext ctx, Object msg) throws Exception {
//                                System.out.println(msg);
                                log.debug(String.valueOf(msg.getClass()));
                                //channel.writeAndFlush 将从链尾向前执行outbound，ctx.writeAndFlush 则从当前处理器向前执行outbound
                                nioSocketChannel.writeAndFlush(ctx.alloc().buffer().writeBytes("hello,world".getBytes()));
//                                ctx.writeAndFlush(ctx.alloc().buffer().writeBytes("hello,world".getBytes()));
                                super.channelRead(ctx,msg);
                            }
                        });
                        //Outbound tail -> handler2 ->handler1 -> head,与inbound相反，先添加handler后执行
                        pipeline.addLast("out_handler1",new ChannelOutboundHandlerAdapter(){
                            @Override
                            public void write(ChannelHandlerContext ctx, Object msg, ChannelPromise promise) throws Exception {
                                log.debug("out_handler1");
                                super.write(ctx, msg, promise);
                            }
                        });
                        pipeline.addLast("out_handler2",new ChannelOutboundHandlerAdapter(){
                            @Override
                            public void write(ChannelHandlerContext ctx, Object msg, ChannelPromise promise) throws Exception {
                                log.debug("out_handler2");
                                super.write(ctx, msg, promise);
                            }
                        });
                    }
                })
                .bind(8481);

//        NioEventLoopGroup group = new NioEventLoopGroup();
//        EventLoop next = group.next();
//        Future<Integer> future = next.submit(new Callable<Integer>() {
//            @Override
//            public Integer call() throws Exception {
//                return 50;
//            }
//        });
//        future.addListener(new GenericFutureListener<Future<? super Integer>>() {
//            @Override
//            public void operationComplete(Future<? super Integer> future) throws Exception {
//                Object now = future.getNow();
//            }
//        });




//        NioEventLoopGroup group = new NioEventLoopGroup();
//        EventLoop next = group.next();
//        DefaultPromise<Integer> defaultPromise = new DefaultPromise<>(next);
//        new Thread(()->{
//            try {
//                Thread.sleep(1000);
//                defaultPromise.setSuccess(1);
//            } catch (InterruptedException e) {
//                defaultPromise.setFailure(e);
//                throw new RuntimeException(e);
//            }
//
//        },"promise").start();
//        log.debug("{}",defaultPromise.get());




//        ChannelInboundHandlerAdapter ih1 = new ChannelInboundHandlerAdapter(){
//            @Override
//            public void channelRead(ChannelHandlerContext ctx, Object msg) throws Exception {
//                log.debug("ih1");
//                super.channelRead(ctx, msg);
//            }
//        };
//        ChannelInboundHandlerAdapter ih2 = new ChannelInboundHandlerAdapter(){
//            @Override
//            public void channelRead(ChannelHandlerContext ctx, Object msg) throws Exception {
//                log.debug("ih2");
//                super.channelRead(ctx, msg);
//            }
//        };
//        ChannelOutboundHandlerAdapter oh1 = new ChannelOutboundHandlerAdapter() {
//            @Override
//            public void write(ChannelHandlerContext ctx, Object msg, ChannelPromise promise) throws Exception {
//                log.debug("oh1");
//                super.write(ctx, msg, promise);
//            }
//        };
//        ChannelOutboundHandlerAdapter oh2 = new ChannelOutboundHandlerAdapter() {
//            @Override
//            public void write(ChannelHandlerContext ctx, Object msg, ChannelPromise promise) throws Exception {
//                log.debug("oh2");
//                super.write(ctx, msg, promise);
//            }
//        };
//
//        EmbeddedChannel embeddedChannel = new EmbeddedChannel(ih1,ih2,oh1,oh2);
//        embeddedChannel.writeOneInbound("hello");
//        embeddedChannel.writeOneOutbound("world");
    }
}

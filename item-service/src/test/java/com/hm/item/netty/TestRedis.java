package com.hm.item.netty;

import io.netty.bootstrap.Bootstrap;
import io.netty.buffer.ByteBuf;
import io.netty.channel.*;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.nio.NioSocketChannel;
import io.netty.handler.codec.MessageToMessageCodec;
import io.netty.handler.logging.LoggingHandler;
import lombok.extern.slf4j.Slf4j;

import java.io.ByteArrayInputStream;
import java.io.ObjectInputStream;
import java.net.InetSocketAddress;
import java.nio.charset.Charset;
import java.util.List;

@Slf4j
public class TestRedis extends MessageToMessageCodec<ByteBuf,String> {
    public static void main(String[] args) throws InterruptedException {

        final byte[] LINE = {13,10};

        NioEventLoopGroup group = new NioEventLoopGroup();
        Bootstrap handler = new Bootstrap()
                .group(group)
                .channel(NioSocketChannel.class)
//                .option(ChannelOption.CONNECT_TIMEOUT_MILLIS,500) //连接超时，系统最大2s，大于2s也会触发系统的超时
//                .option(ChannelOption.SO_TIMEOUT,200) //只用于io操作如accept read时会无限阻塞，这个值表示最大阻塞时间

                .handler(new ChannelInitializer<NioSocketChannel>() {
                    @Override
                    protected void initChannel(NioSocketChannel nioSocketChannel) throws Exception {
                        ChannelPipeline pipeline = nioSocketChannel.pipeline();
                        pipeline.addLast(new LoggingHandler());

//                        pipeline.addLast(new IdleStateHandler(5,5,5));  //空闲检测
//                        pipeline.addLast(new ChannelDuplexHandler(){
//                            @Override
//                            public void userEventTriggered(ChannelHandlerContext ctx, Object evt) throws Exception {
//                                IdleStateEvent evt1 = (IdleStateEvent) evt;
//                                if (evt1.state() == IdleState.READER_IDLE) {                        //心跳检测
//                                    ctx.channel().close();
//                                }
//                                super.userEventTriggered(ctx, evt);
//                            }
//                        });




//                        pipeline.addLast(new HttpServerCodec());//http的编解码器
//                        pipeline.addLast(new SimpleChannelInboundHandler<HttpRequest>() { //只关注httpRequest
//                            @Override
//                            protected void channelRead0(ChannelHandlerContext channelHandlerContext, HttpRequest httpRequest) throws Exception {
//                                DefaultFullHttpResponse httpResponse = new DefaultFullHttpResponse(httpRequest.protocolVersion(), HttpResponseStatus.OK);
//                                byte[] bytes = "hello,world".getBytes();
//                                httpResponse.headers().setInt(CONTENT_LENGTH,bytes.length);
//                                httpResponse.content().writeBytes(bytes);
//                            }
//                        });
//                        pipeline.addLast(new SimpleChannelInboundHandler<HttpContent>() {//只关注请求体
//                            @Override
//                            protected void channelRead0(ChannelHandlerContext channelHandlerContext, HttpContent httpContent) throws Exception {
//
//                            }
//                        });
                        pipeline.addLast(new ChannelInboundHandlerAdapter() {
                            @Override
                            public void channelActive(ChannelHandlerContext ctx) throws Exception {
                                ByteBuf buffer = ctx.alloc().buffer();
                                buffer.writeBytes("AUTH 324637".getBytes());
                                buffer.writeBytes(LINE);
                                buffer.writeBytes("*3".getBytes());
                                buffer.writeBytes(LINE);
                                buffer.writeBytes("$3".getBytes());
                                buffer.writeBytes(LINE);
                                buffer.writeBytes("set".getBytes());
                                buffer.writeBytes(LINE);
                                buffer.writeBytes("$4".getBytes());
                                buffer.writeBytes(LINE);
                                buffer.writeBytes("name".getBytes());
                                buffer.writeBytes(LINE);
                                buffer.writeBytes("$4".getBytes());
                                buffer.writeBytes(LINE);
                                buffer.writeBytes("LIOU".getBytes());
                                buffer.writeBytes(LINE);
                                nioSocketChannel.writeAndFlush(buffer);
                                super.channelActive(ctx);
                            }
                            @Override
                            public void channelRead(ChannelHandlerContext ctx, Object msg) throws Exception {
                                ByteBuf byteBuf = (ByteBuf) msg;
                                System.out.println(byteBuf.toString(Charset.defaultCharset()));
                                super.channelRead(ctx, msg);
                            }
                        });
                    }
                });
        ChannelFuture channelFuture = handler.connect(new InetSocketAddress("192.168.8.3", 6379)).sync();
        Channel channel = channelFuture.channel();
        ChannelFuture closeFuture = channel.closeFuture();


    }



    @Override
    protected void encode(ChannelHandlerContext channelHandlerContext, String s, List<Object> list) throws Exception {
        byte[] ins = Serializable.Algorithm.JAVA.ins(s);
        ByteBuf buffer = channelHandlerContext.alloc().buffer();
        buffer.writeBytes(ins);
        list.add(buffer);
    }

    @Override
    protected void decode(ChannelHandlerContext channelHandlerContext, ByteBuf byteBuf, List<Object> list) throws Exception {
        int length = byteBuf.readInt();//如果是长度
        byte[] bytes = new byte[length];
         byteBuf.readBytes(bytes,0,length);
        ObjectInputStream objectInputStream = new ObjectInputStream(new ByteArrayInputStream(bytes));
        String s = (String)objectInputStream.readObject(); //如何将bytebuf还原为对象
        list.add(s);//传递
    }

}

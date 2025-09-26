package com.hm.item.netty;

import io.netty.bootstrap.ServerBootstrap;
import io.netty.buffer.ByteBuf;
import io.netty.channel.*;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.nio.NioServerSocketChannel;
import io.netty.channel.socket.nio.NioSocketChannel;
import lombok.extern.slf4j.Slf4j;

import java.nio.charset.StandardCharsets;

import static io.netty.buffer.ByteBufUtil.appendPrettyHexDump;
import static io.netty.util.internal.StringUtil.NEWLINE;

@Slf4j
public class NettyServer {
    public static void main(String[] args) {
        new ServerBootstrap()
                .group(new NioEventLoopGroup())
                .channel(NioServerSocketChannel.class)
                // 系统接收buf缓冲大小（滑动窗口）
//                .option(ChannelOption.SO_RCVBUF,10)
                //netty接收缓冲区大小
//                .childOption(ChannelOption.RCVBUF_ALLOCATOR,new AdaptiveRecvByteBufAllocator(16,16,16))  //源码
//                .childOption(ChannelOption.SO_BACKLOG,1024)//全连接队列大小，和操作系统的取两方最小值
//                .option(ChannelOption.TCP_NODELAY,true)// nagle算法（write一定量才发送），默认为启动，true关闭nagle   MSS将数据分段
                //Allocator RCV_ALLOCATOR 源码 ChannelConfig
                .childHandler(new ChannelInitializer<NioSocketChannel>() {
                    @Override
                    protected void initChannel(NioSocketChannel nioSocketChannel) throws Exception {
                        ChannelPipeline pipeline = nioSocketChannel.pipeline();
//                        pipeline.addLast(new FixedLengthFrameDecoder(10));//定长解码器
//                        pipeline.addLast(new LineBasedFrameDecoder(10));//已/n或/r/n 为分隔符

//                        ByteBuf deli = nioSocketChannel.alloc().buffer();
//                        deli.writeCharSequence("/mnknl",StandardCharsets.UTF_8);
//                        pipeline.addLast(new DelimiterBasedFrameDecoder(10,deli));//自定义分隔符

//                        pipeline.addLast(new LengthFieldBasedFrameDecoder(
//                                65536+2,0,2,0,0));//全自定义

                        pipeline.addLast(new ChannelInboundHandlerAdapter(){
                            @Override
                            public void channelRead(ChannelHandlerContext ctx, Object msg) throws Exception {
                                ByteBuf byteBuf = ctx.alloc().buffer();
                                byteBuf.writeBytes((ByteBuf) msg);
                                ByteBuf copy = byteBuf.copy();
                                CharSequence charSequence = copy.readCharSequence(copy.readableBytes(), StandardCharsets.UTF_8);
                                boolean equals = charSequence.toString().equals("114514");
                                log.debug("receive: "+byteBuf.toString(StandardCharsets.UTF_8));
                                log(byteBuf);
                                if (equals){
                                    ByteBuf buf = ctx.alloc().buffer();
                                    buf.writeCharSequence("1919810",StandardCharsets.UTF_8);
                                    nioSocketChannel.writeAndFlush(buf);

                                }else {
                                    byteBuf.writeCharSequence(" confirm",StandardCharsets.UTF_8);
                                    nioSocketChannel.writeAndFlush(byteBuf);
                                }
                                byteBuf.release();
                                copy.release();
                                super.channelRead(ctx, msg);
                            }
                        })
                                .addLast(new ChannelOutboundHandlerAdapter(){
                                    @Override
                                    public void write(ChannelHandlerContext ctx, Object msg, ChannelPromise promise) throws Exception {
                                        ByteBuf byteBuf = (ByteBuf) msg;
                                        byteBuf.writeCharSequence(" now out",StandardCharsets.UTF_8);
                                        super.write(ctx, msg, promise);
                                    }
                                });
                    }
                }).bind(8501);

    }
    public static void log(ByteBuf byteBuf){
        int length = byteBuf.readableBytes();
        int row = length / 16 + (length % 15 == 0 ? 0 : 1) + 4;

        StringBuilder builder = new StringBuilder(row*80*2);
        builder.append("read Index:").append(byteBuf.readerIndex())
                .append(" write Index:").append(byteBuf.writerIndex())
                .append(" capacity:").append(byteBuf.capacity())
                .append(NEWLINE);
        appendPrettyHexDump(builder,byteBuf);
        System.out.println(builder);
    }
}

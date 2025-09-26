package com.hm.item.netty;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.ByteBufAllocator;
import io.netty.buffer.CompositeByteBuf;

import java.nio.charset.StandardCharsets;

import static io.netty.buffer.ByteBufUtil.appendPrettyHexDump;
import static io.netty.util.internal.StringUtil.NEWLINE;

public class NettyByteBuf {
    public static void main(String[] args) {
        //Dio.netty.allocator.type={unpooled|pooled} 4.1后除安卓默认池化
        ByteBuf buffer = ByteBufAllocator.DEFAULT.buffer(17);//默认直接
        //byteBuf扩容 minCapacity newCapacity fastCapacity
        ByteBufAllocator.DEFAULT.heapBuffer(10);//堆内存buf
        ByteBufAllocator.DEFAULT.directBuffer(10);//直接内存buf
        System.out.println(buffer.getClass());
        String stringBuilder = "a".repeat(15);
//        String stringBuilder ="a";
        log(buffer);
        buffer.writeBytes(stringBuilder.getBytes(StandardCharsets.UTF_8));
        buffer.writeInt(5);
        buffer.writeBoolean(true);
        log(buffer);

//        buffer.markReaderIndex();
//        ByteBuf byteBuf = buffer.readBytes(15);
//        log(buffer);
//        buffer.resetReaderIndex();
//        log(buffer);
//        buffer.getBytes(10,new byte[11]);//get不改变readIndex位置
//        log(buffer);

        ByteBuf slice = buffer.slice(0,10);//切片
        slice.retain();
        ByteBuf slice2 = buffer.slice(10, 10);
        slice2.retain();
        log(slice);
        log(slice2);
        slice.release();
        slice2.release();
        log(buffer);
        ByteBuf duplicate = buffer.duplicate();//全零拷贝,且无切片大小限制,与原buf地址一致
        log(duplicate);
        ByteBuf copy = buffer.copy();//深拷贝与原buf无关
        CompositeByteBuf compositeByteBuf = ByteBufAllocator.DEFAULT.compositeBuffer();

        ByteBuf cb1 = ByteBufAllocator.DEFAULT.buffer();
        cb1.writeCharSequence("123456",StandardCharsets.UTF_8);
        ByteBuf cb2 = ByteBufAllocator.DEFAULT.buffer();
        cb2.writeCharSequence("asdfgh",StandardCharsets.UTF_8);
        compositeByteBuf.addComponents(true,cb1,cb2);//用于组合多个bytebuf，地址相同
        cb1.writeBoolean(true);//新增对compos无用，只有零拷贝时存在的下标有用
        cb1.setCharSequence(1,"$",StandardCharsets.UTF_8);//有用
        compositeByteBuf.writeCharSequence("nou",StandardCharsets.UTF_8);//对原数据不影响
        log(compositeByteBuf);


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

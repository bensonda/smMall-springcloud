package com.hm.item.netty;

import io.netty.buffer.ByteBuf;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.ObjectOutputStream;

public interface Serializable {
    <T> byte[] ins(T object);
    <T> T ous(Class<T> clazz, ByteBuf byteBuf);

    enum Algorithm implements Serializable {
        JAVA {
            @Override
            public <T> byte[] ins(T object) {
                try {
                    ByteArrayOutputStream byteArrayOutputStream = new ByteArrayOutputStream();
                    ObjectOutputStream objectOutputStream = new ObjectOutputStream(byteArrayOutputStream);
                    objectOutputStream.writeObject(object);
                    return byteArrayOutputStream.toByteArray();
                } catch (IOException e) {
                    throw new RuntimeException(e);
                }
            }

            @Override
            public <T> T ous(Class<T> clazz, ByteBuf byteBuf) {
                return null;
            }
        }
    }
}

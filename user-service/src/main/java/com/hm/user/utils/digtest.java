package com.hm.user.utils;

import org.bouncycastle.crypto.Digest;
import org.bouncycastle.crypto.digests.SHA3Digest;
import org.bouncycastle.util.encoders.Hex;

public class digtest {
    public static void main(String[] args) {
        byte[] bytes = "32463719".getBytes();
        Digest digest = new SHA3Digest(256);
        digest.update(bytes, 0, bytes.length);
        byte[] rsData = new byte[digest.getDigestSize()];
        digest.doFinal(rsData, 0);
        System.out.println(Hex.toHexString(rsData));
        //System.out.println("5024621f45f68e3f76b04387c74ca8a88b375709862d781e076398d5df7a613e".equals(Hex.toHexString(rsData)));
    }
}

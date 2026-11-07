package com.zyl.zaiagent.chatMemory;

import com.esotericsoftware.kryo.Kryo;
import com.esotericsoftware.kryo.io.Input;
import com.esotericsoftware.kryo.io.Output;

import java.io.ByteArrayOutputStream;
import java.util.ArrayList;

/**
 * Kryo 序列化工具
 * Kryo 实例非线程安全，使用 ThreadLocal 每线程一个实例
 */
public final class KryoUtil {

    private KryoUtil() {
    }

    private static final ThreadLocal<Kryo> KRYO = ThreadLocal.withInitial(() -> {
        Kryo kryo = new Kryo();
        // 允许未显式注册的类型按其类名序列化
        kryo.setRegistrationRequired(false);
        kryo.setReferences(true);
        // 预注册存储相关类型，减小体积并提升稳定性
        kryo.register(ChatSession.class);
        kryo.register(ChatSession.StoredMessage.class);
        kryo.register(ArrayList.class);
        kryo.register(String.class);
        return kryo;
    });

    /**
     * 将对象序列化为字节数组
     */
    public static byte[] serialize(Object obj) {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        try (Output output = new Output(bos)) {
            KRYO.get().writeClassAndObject(output, obj);
        }
        return bos.toByteArray();
    }

    /**
     * 将字节数组反序列化为对象
     */
    public static <T> T deserialize(byte[] bytes, Class<T> type) {
        try (Input input = new Input(bytes)) {
            Object obj = KRYO.get().readClassAndObject(input);
            return type.cast(obj);
        }
    }

}

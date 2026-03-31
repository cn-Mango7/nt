package com.example.mq;
import io.netty.channel.CombinedChannelDuplexHandler;
public class MyMsgCodec extends CombinedChannelDuplexHandler<MyMsgDecoder, MyMsgEncoder> {
    public MyMsgCodec() { super(new MyMsgDecoder(), new MyMsgEncoder()); }
}

package com.guvenliileti.kripto.model.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.util.List;

@Data
public class SendSMSResult {
    @JsonProperty("ErrorCode")
    private int errorCode;

    @JsonProperty("PacketId")
    private String packetId;

    @JsonProperty("MessageIdList")
    private MessageIdList messageIdList;

    public static class MessageIdList {
        @JsonProperty("MessageId")
        private List<String> messageId;
    }

    @Override
    public String toString() {
        return "SendSMSResult{" +
                "errorCode=" + errorCode +
                ", packetId='" + packetId + '\'' +
                ", messageIdList=" + messageIdList +
                '}';
    }
}

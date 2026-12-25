package com.guvenliileti.kripto.model.request;


import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@NoArgsConstructor
@AllArgsConstructor
@Data
public class GenericRequest<T> {
    private T data;

    public void processData(GenericRequest<T> request)
    {
        Object requestData = request.getData();
    }
}

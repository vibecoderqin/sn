package com.supernuker.client.config;

public class NukeCube {
    public BlockCorner first;
    public BlockCorner second;

    public boolean isComplete() {
        return first != null && second != null;
    }
}
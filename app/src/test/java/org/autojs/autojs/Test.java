package org.autojs.autojs;

public class Test {
    @org.junit.Test
    public void test() {
        System.out.println("ws://192.168.2.209:9317".matches("^(ws|wss)://.*"));
    }
}

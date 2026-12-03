package server;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public class User {
    String id;
    String pw;
    String name;
    Set<User> friends = ConcurrentHashMap.newKeySet();
    Set<User> friendRequests = ConcurrentHashMap.newKeySet();
    Set<ChatRoom> rooms = ConcurrentHashMap.newKeySet();

    User(String id, String pw, String name) {
        this.id = id;
        this.pw = pw;
        this.name = name;
    }

    @Override
    public String toString() {
        return id;
    }
}

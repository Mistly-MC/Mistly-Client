package online.mistylauncher.client.net;

/**
 * The last message a Mistly friend wrote to you, as its notification showed it: the one the reply
 * key answers. {@code uuid} is the friend's (with dashes), {@code text} already cleaned and cut.
 */
public record FriendMessage(String uuid, String name, String text) {
}

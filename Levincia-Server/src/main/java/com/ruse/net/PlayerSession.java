package com.ruse.net;

import org.jboss.netty.channel.Channel;

import com.ruse.GameSettings;
import com.ruse.net.packet.Packet;
import com.ruse.net.packet.PacketBuilder;
import com.ruse.net.packet.PacketConstants;
import com.ruse.net.packet.PacketListener;
import com.ruse.net.packet.codec.PacketDecoder;
import com.ruse.net.packet.impl.ButtonClickPacketListener;
import com.ruse.net.packet.impl.EquipPacketListener;
import com.ruse.net.packet.impl.ItemActionPacketListener;
import com.ruse.world.entity.impl.mini.MiniPlayer;
import com.ruse.world.entity.impl.player.Player;

/**
 * The session handler dedicated to a player that will handle input and output
 * operations.
 *
 * @author lare96 <http://github.com/lare96>
 * @author blakeman8192
 */
public final class PlayerSession {

	/**
	 * The queue of messages that will be handled on the next sequence.
	 */
	private final TickPacketQueue<Packet> incoming = new TickPacketQueue<>(GameSettings.DECODE_LIMIT);

	/**
	 * The channel that will manage the connection for this player.
	 */
	private final Channel channel;

	/**
	 * The player I/O operations will be executed for.
	 */
	private volatile Player player;

	/**
	 * The current state of this I/O session.
	 */
	private volatile SessionState state = SessionState.CONNECTED;

	/**
	 * Creates a new {@link PlayerSession}.
	 *
	 * @param key      the selection key registered to the selector.
	 * @param response the current login response for this session.
	 */
	public PlayerSession(Channel channel) {
		this.channel = channel;
	}

	/**
	 * Queues the {@code msg} for this session to be encoded and sent to the client.
	 *
	 * @param msg the message to queue.
	 */
	public void queueMessage(PacketBuilder msg) {
		if (player instanceof MiniPlayer) {
			return;
		}
		try {
			if (player == null || player.isBot()) {
				return;
			}
			if (!channel.isOpen())
				return;
			channel.write(msg.toPacket());
		} catch (Exception ex) {
			ex.printStackTrace();
		}
	}

	/**
	 * Processes all of the queued messages from the {@link PacketDecoder} by
	 * polling the internal queue, and then handling them via the
	 * handleInputMessage.
	 */
	public void handleQueuedMessages() {
		TickPacketQueue.Batch<Packet> batch = incoming.drain();
		if (player == null) {
			return;
		}
		if (batch.messages.isEmpty()) {
			player.afkTicks++;
		}
		for (Packet msg : batch.messages) {
			// Teleports, duels and other transitions can invalidate queued clicks.
			if (!incoming.isCurrent(batch)) {
				break;
			}
			handleInputMessage(msg);
		}
	}

	/**
	 * Handles an incoming message.
	 *
	 * @param msg The message to handle.
	 */
	public void handleInputMessage(Packet msg) {
		if (msg == null || player == null) {
			return;
		}
		int op = msg.getOpcode();
		if (op < 0 || op >= PacketConstants.PACKETS.length) {
			return;
		}
		PacketListener listener = PacketConstants.PACKETS[op];
		if (listener != null) {
			listener.handleMessage(player, msg);
		}
	}

	/**
	 * Uses state-machine to handle upstream messages from Netty.
	 *
	 * @param msg the message to handle.
	 */
	public void handleIncomingMessage(Packet msg) {
		if (msg != null && msg.getOpcode() >= 0 && msg.getOpcode() < PacketConstants.PACKETS.length) {
			// Refuse excess traffic without discarding the valid clicks already queued.
			incoming.offer(msg, prioritizedPacket(msg.getOpcode()));
		}
	}

	public void clearMessages() {
		incoming.clear();
	}

	public static boolean prioritizedPacket(int op) {
		return op == EquipPacketListener.OPCODE || op == ItemActionPacketListener.FIRST_ITEM_ACTION_OPCODE
				|| op == ButtonClickPacketListener.OPCODE;
	}

	/**
	 * Gets the player I/O operations will be executed for.
	 *
	 * @return the player I/O operations.
	 */
	public Player getPlayer() {
		return player;
	}

	/**
	 * Gets the current state of this I/O session.
	 *
	 * @return the current state.
	 */
	public SessionState getState() {
		return state;
	}

	/**
	 * Sets the value for {@link PlayerSession#state}.
	 *
	 * @param state the new value to set.
	 */
	public void setState(SessionState state) {
		this.state = state;
	}

	public Channel getChannel() {
		return channel;
	}

	public void setPlayer(Player player) {
		this.player = player;
	}
}

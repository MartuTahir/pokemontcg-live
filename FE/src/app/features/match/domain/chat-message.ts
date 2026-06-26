/**
 * A single in-match chat message as exposed by the backend.
 */
export interface MatchChatMessage {
  readonly seq: number;
  readonly matchId: number;
  readonly senderId: number;
  readonly senderUsername: string;
  readonly text: string;
  readonly sentAt: string;
  readonly clientKey?: string;
  readonly pending?: boolean;
}

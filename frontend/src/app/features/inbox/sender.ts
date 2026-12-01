/** Name to show for a sender: the display name, else the address. */
export function senderName(message: { fromName?: string; fromAddress?: string }): string {
  return message.fromName?.trim() || message.fromAddress || 'Unknown sender';
}

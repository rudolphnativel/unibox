/** Reads the emails caught by Mailpit through its API. */
const MAILPIT_URL = process.env['MAILPIT_URL'] ?? 'http://localhost:8025';

interface MessageSummary {
  ID: string;
  To: { Address: string }[];
  Subject: string;
}

export async function linkSentTo(address: string, path: string): Promise<string> {
  const deadline = Date.now() + 30_000;
  while (Date.now() < deadline) {
    const search = await fetch(
      `${MAILPIT_URL}/api/v1/search?query=${encodeURIComponent(`to:"${address}"`)}`,
    );
    const { messages } = (await search.json()) as { messages: MessageSummary[] };
    for (const summary of messages) {
      const message = await fetch(`${MAILPIT_URL}/api/v1/message/${summary.ID}`);
      const { Text } = (await message.json()) as { Text: string };
      const link = Text.match(new RegExp(`https?://\\S+${path}\\?token=[\\w%-]+`));
      if (link) {
        return link[0];
      }
    }
    await new Promise((resolve) => setTimeout(resolve, 1_000));
  }
  throw new Error(`No email with a ${path} link reached ${address}`);
}

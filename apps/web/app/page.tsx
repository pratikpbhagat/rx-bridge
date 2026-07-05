import Link from "next/link";

export default function Home() {
  return (
    <div className="flex flex-col gap-6">
      <h1 className="text-4xl font-semibold tracking-tight">
        Online private prescribing, done properly.
      </h1>
      <p className="max-w-2xl text-lg text-zinc-600 dark:text-zinc-400">
        Complete a short clinical consultation, get reviewed by a licensed prescriber, and
        manage clinically-adjustable subscriptions — all in one place.
      </p>
      <div>
        <Link
          href="/treatments"
          className="inline-block rounded-md bg-zinc-900 px-5 py-3 text-white hover:bg-zinc-700 dark:bg-white dark:text-black dark:hover:bg-zinc-300"
        >
          Browse treatments
        </Link>
      </div>
    </div>
  );
}

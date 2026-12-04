/** The yellow primary button of a form; shows `busyLabel` and is disabled while the form is being sent. */
const SubmitButton = ({ busy, label, busyLabel }: { busy: boolean; label: string; busyLabel: string }) => (
    <button
        type="submit"
        disabled={busy}
        className="mt-2 inline-flex min-h-11 items-center justify-center rounded-[0.65rem] bg-brand px-4 py-2 font-medium text-on-brand transition-all hover:bg-brand-hover disabled:cursor-wait disabled:opacity-70"
    >
        {busy ? busyLabel : label}
    </button>
);

export default SubmitButton;

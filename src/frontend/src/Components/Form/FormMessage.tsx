/** A form's result: an error (announced as an alert) or a success (announced politely). */
const FormMessage = ({ kind, children }: { kind: 'error' | 'success'; children: string }) =>
    kind === 'error' ? (
        <p role="alert" className="rounded-lg border border-danger/30 bg-danger/10 p-3 text-sm text-danger-hover">
            {children}
        </p>
    ) : (
        <p role="status" className="rounded-lg border border-success/30 bg-success/10 p-3 text-sm text-success">
            {children}
        </p>
    );

export default FormMessage;

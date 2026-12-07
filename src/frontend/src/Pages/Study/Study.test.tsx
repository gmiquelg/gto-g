import { act, fireEvent, screen, waitFor, within } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { useLocation } from 'react-router';
import { describe, expect, it } from 'vitest';
import type { Spot } from '@/Api/FormatsApi';
import { FORMATS, POSITIONS, ROOT_SPOT, spotBody, spotUrl, VS_OPEN_SPOT } from '@/Test/Fixtures';
import { mockApi, NEVER, offlineApi, type Route } from '@/Test/MockApi';
import { renderWithProviders } from '@/Test/Render';
import Study from './Study';

/** Shows the router's query string, to check what the page put in the URL. */
const Search = () => <output data-testid="search">{useLocation().search}</output>;

function renderStudy(routes: Record<string, Route> = {}, route = '/study') {
    const fetchMock = mockApi({
        '/api/formats': FORMATS,
        '/api/positions': POSITIONS,
        [spotUrl('')]: spotBody(ROOT_SPOT),
        [spotUrl('LJ:R2.5')]: spotBody(VS_OPEN_SPOT),
        ...routes,
    });
    const view = renderWithProviders(
        <>
            <Study />
            <Search />
        </>,
        { route },
    );
    return { ...view, fetchMock };
}

/** A first-in spot: everyone before `actor` folded. */
const firstIn = (actor: string, path: string): Spot => ({
    ...ROOT_SPOT,
    actor,
    path,
    choices: [
        { kind: 'fold', sizeBb: null, childPath: null },
        { kind: 'raise', sizeBb: 2.5, childPath: null },
    ],
});
const FOLDED_TO_BTN = {
    [spotUrl('LJ:F')]: spotBody(firstIn('HJ', 'LJ:F')),
    [spotUrl('LJ:F HJ:F')]: spotBody(firstIn('CO', 'LJ:F HJ:F')),
    [spotUrl('LJ:F HJ:F CO:F')]: spotBody(firstIn('BTN', 'LJ:F HJ:F CO:F')),
};

const search = () => screen.getByTestId('search').textContent;
const cell = (hand: string) => screen.getByRole('gridcell', { name: new RegExp(`^${hand}:`) });

describe('Study page', () => {
    it('opens the first format with data on its first spot', async () => {
        renderStudy();

        expect(await screen.findByRole('gridcell', { name: 'AA: Raise 2.5 100 %' })).toBeInTheDocument();
        expect(screen.getAllByRole('gridcell')).toHaveLength(169);
        expect(cell('AKs')).toHaveAccessibleName('AKs: Raise 2.5 60 %, Fold 40 %');
        expect(within(cell('AKs')).getByTestId('segment-1')).toHaveStyle({ width: '60%' });
        expect(screen.getByText('Pot 1.5 BB · LJ to call 1 BB')).toBeInTheDocument();
        expect(screen.getByRole('button', { name: 'Cash' })).toHaveAttribute('aria-pressed', 'true');
        expect(screen.getByText('Approximate')).toBeInTheDocument();
        // One card per position: LJ to act with its choices, the others still to act with their stacks.
        const lj = screen.getByRole('group', { name: 'Choices of LJ' });
        expect(lj).toHaveTextContent('LJ100');
        expect(within(lj).getByRole('button', { name: 'Fold' })).toBeEnabled();
        expect(screen.getByRole('button', { name: 'Fold to SB' })).toHaveTextContent('SB99.5');
        // Folding around to the big blind ends the hand, so its card is not a link.
        expect(screen.queryByRole('button', { name: 'Fold to BB' })).not.toBeInTheDocument();
        expect(screen.getByRole('navigation', { name: 'Actions so far' })).toHaveTextContent('BB99');
        expect(document.title).toBe('Study | GTO-G');
    });

    it('summarizes every choice over all hands, weighted by combos', async () => {
        renderStudy();
        const summary = await screen.findByRole('region', { name: 'All hands' });
        // AA (6 combos) + 60 % of AKs (4 combos) = 8.4 of 1,326 combos.
        expect(within(summary).getByText('Raise 2.5').parentElement).toHaveTextContent('0.6 % · 8.4 combos');
        expect(within(summary).getByText('Fold').parentElement).toHaveTextContent('99.4 % · 1,317.6 combos');
    });

    it('walks forward through the cards and back, keeping the spot in the URL', async () => {
        const user = userEvent.setup();
        renderStudy();

        await user.click(
            within(await screen.findByRole('group', { name: 'Choices of LJ' })).getByRole('button', {
                name: 'Raise 2.5',
            }),
        );
        expect(search()).toBe('?format=cash-6max-100bb&path=LJ:R2.5');
        expect(await screen.findByText('Pot 4 BB · HJ to call 2.5 BB')).toBeInTheDocument();

        // LJ's card keeps its choices, the one taken marked; HJ is to act, and only the 3-bet has data after it.
        expect(screen.getByRole('button', { name: 'Raise 2.5', current: 'step' })).toBeInTheDocument();
        const hj = screen.getByRole('group', { name: 'Choices of HJ' });
        expect(hj).toHaveTextContent('HJ100');
        expect(within(hj).getByRole('button', { name: 'Fold' })).toBeDisabled();
        expect(within(hj).getByRole('button', { name: 'Call 2.5' })).toBeDisabled();
        expect(within(hj).getByRole('button', { name: 'All-in 100' })).toBeDisabled();
        expect(within(hj).getByRole('button', { name: 'Raise 7.5' })).toBeEnabled();

        await user.click(screen.getByRole('button', { name: 'Back to LJ' }));
        expect(search()).toBe('?format=cash-6max-100bb');
        expect(await screen.findByText('Pot 1.5 BB · LJ to call 1 BB')).toBeInTheDocument();
    });

    it('opens a spot loaded ahead at once, with no loading state', async () => {
        const user = userEvent.setup();
        const { fetchMock } = renderStudy();
        await screen.findByRole('grid');
        // The spots the current choices open are loaded in the background.
        await waitFor(() => expect(fetchMock).toHaveBeenCalledWith(spotUrl('LJ:R2.5'), expect.anything()));
        await act(async () => {});

        await user.click(
            within(screen.getByRole('group', { name: 'Choices of LJ' })).getByRole('button', { name: 'Raise 2.5' }),
        );
        expect(screen.getByText('Pot 4 BB · HJ to call 2.5 BB')).toBeInTheDocument();
        expect(screen.queryByRole('status', { name: 'Loading' })).not.toBeInTheDocument();
    });

    it('keeps the current spot on screen while the next one loads', async () => {
        const user = userEvent.setup();
        renderStudy({ [spotUrl('LJ:R2.5')]: NEVER });
        await user.click(
            within(await screen.findByRole('group', { name: 'Choices of LJ' })).getByRole('button', {
                name: 'Raise 2.5',
            }),
        );

        expect(search()).toBe('?format=cash-6max-100bb&path=LJ:R2.5');
        expect(screen.getByText('Pot 1.5 BB · LJ to call 1 BB').closest('[aria-busy]')).toHaveAttribute(
            'aria-busy',
            'true',
        );
        expect(screen.getAllByRole('gridcell')).toHaveLength(169);
    });

    it('opens the spot named in the URL', async () => {
        renderStudy({}, '/study?format=cash-6max-100bb&path=LJ:R2.5');
        expect(await screen.findByText('Pot 4 BB · HJ to call 2.5 BB')).toBeInTheDocument();
        expect(cell('AA')).toHaveAccessibleName('AA: All-in 100 20 %, Raise 7.5 80 %');
    });

    it('jumps to a later position by folding around to it', async () => {
        const user = userEvent.setup();
        renderStudy(FOLDED_TO_BTN);
        await user.click(await screen.findByRole('button', { name: 'Fold to BTN' }));
        expect(search()).toBe('?format=cash-6max-100bb&path=LJ:F+HJ:F+CO:F');
        expect(await screen.findByText('Pot 1.5 BB · BTN to call 1 BB')).toBeInTheDocument();
        expect(screen.getAllByRole('button', { name: 'Fold', current: 'step' })).toHaveLength(3);
        expect(screen.getByRole('group', { name: 'Choices of BTN' })).toBeInTheDocument();
    });

    it("shows the later players' default options, and choosing one folds everyone before them", async () => {
        const user = userEvent.setup();
        const btnOpen = 'LJ:F HJ:F CO:F BTN:R2.5';
        const btn = firstIn('BTN', 'LJ:F HJ:F CO:F');
        renderStudy({
            ...FOLDED_TO_BTN,
            [spotUrl('LJ:F HJ:F CO:F')]: spotBody({
                ...btn,
                choices: [btn.choices[0]!, { kind: 'raise', sizeBb: 2.5, childPath: btnOpen }],
            }),
            [spotUrl(btnOpen)]: spotBody({ ...VS_OPEN_SPOT, path: btnOpen, actor: 'SB', toCallBb: 2 }),
        });

        const btnCard = (await screen.findByRole('button', { name: 'Fold to BTN' })).parentElement!;
        const raise = await within(btnCard).findByRole('button', { name: 'Raise 2.5' });
        expect(within(btnCard).getByRole('button', { name: 'Fold' })).toBeDisabled();
        // SB's first-in spot is not in this test's data: its card shows no options.
        expect(
            within(screen.getByRole('button', { name: 'Fold to SB' }).parentElement!).getAllByRole('button'),
        ).toHaveLength(1);

        await user.click(raise);
        expect(search()).toBe('?format=cash-6max-100bb&path=LJ:F+HJ:F+CO:F+BTN:R2.5');
        expect(await screen.findByRole('group', { name: 'Choices of SB' })).toBeInTheDocument();
        expect(screen.getAllByRole('button', { current: 'step' }).map((button) => button.textContent)).toEqual([
            'Fold',
            'Fold',
            'Fold',
            'Raise 2.5',
        ]);
    });

    it('shows formats without data as coming soon', async () => {
        const user = userEvent.setup();
        renderStudy();
        await user.click(await screen.findByRole('button', { name: 'Tournament' }));

        expect(search()).toBe('?format=mtt-6max-100bb');
        expect(screen.getByText('Coming soon: this format has no ranges yet.')).toBeInTheDocument();
        expect(screen.getByRole('button', { name: '20 BB (Soon)' })).toBeDisabled();
        expect(screen.queryByRole('grid')).not.toBeInTheDocument();
    });

    it('moves through the grid with the keyboard and shows the hand details', async () => {
        const user = userEvent.setup();
        renderStudy();
        await screen.findByRole('grid');

        // One tab stop: AA until another cell is visited.
        expect(screen.getAllByRole('gridcell').filter((item) => item.tabIndex === 0)).toEqual([cell('AA')]);
        await user.click(cell('AA'));
        expect(cell('AA')).toHaveFocus();
        await user.keyboard('{ArrowRight}');
        expect(cell('AKs')).toHaveFocus();
        const details = screen.getByRole('region', { name: 'AKs · 4 combos' });
        expect(within(details).getByText('Raise 2.5').parentElement).toHaveTextContent('60 %');

        await user.keyboard('{End}');
        expect(cell('A2s')).toHaveFocus();
        await user.keyboard('{ArrowDown}{Home}');
        expect(cell('AKo')).toHaveFocus();
        await user.keyboard('{ArrowUp}{ArrowLeft}');
        expect(cell('AA')).toHaveFocus();
    });

    it('shows a tooltip on hover and the combos of the tapped hand beside the grid', async () => {
        const user = userEvent.setup();
        renderStudy();
        await user.click(await screen.findByRole('gridcell', { name: /^AKs:/ }));
        expect(cell('AKs')).toHaveAttribute('aria-selected', 'true');

        const tooltip = screen.getByTestId('cell-tooltip');
        expect(tooltip).toHaveTextContent('AKs4 combos');
        expect(tooltip).toHaveTextContent('Fold40 %');
        expect(tooltip).toHaveTextContent('Raise 2.560 %');

        const details = screen.getByRole('region', { name: 'AKs · 4 combos' });
        expect(
            within(within(details).getByRole('list', { name: 'Combos' }))
                .getAllByRole('listitem')
                .map((item) => item.getAttribute('aria-label')),
        ).toEqual(['A♠K♠', 'A♥K♥', 'A♦K♦', 'A♣K♣']);

        await user.hover(cell('72o'));
        expect(screen.getByTestId('cell-tooltip')).toHaveTextContent('72o12 combos');
        expect(screen.getByRole('region', { name: '72o · 12 combos' })).toBeInTheDocument();
        fireEvent.mouseLeave(screen.getByRole('grid'));
        expect(screen.queryByTestId('cell-tooltip')).not.toBeInTheDocument();
        expect(screen.getByRole('region', { name: 'AKs · 4 combos' })).toBeInTheDocument();
    });

    it('shows skeletons while loading, and Retry when the spot fails', async () => {
        const user = userEvent.setup();
        const view = renderStudy({ '/api/formats': NEVER });
        expect(screen.getAllByRole('status', { name: 'Loading' }).length).toBeGreaterThan(0);
        view.unmount();

        offlineApi();
        renderWithProviders(<Study />, { route: '/study?format=cash-6max-100bb' });
        expect((await screen.findAllByRole('alert'))[0]).toHaveTextContent(
            'The server did not answer. Check your connection and try again.',
        );

        mockApi({ '/api/formats': FORMATS, '/api/positions': POSITIONS, [spotUrl('')]: spotBody(ROOT_SPOT) });
        for (const retry of screen.getAllByRole('button', { name: 'Retry' })) await user.click(retry);
        expect(await screen.findByRole('grid')).toBeInTheDocument();
    });

    it('tells when a spot is not in the data, with a way back to the start', async () => {
        const user = userEvent.setup();
        renderStudy({}, '/study?format=cash-6max-100bb&path=LJ:F+HJ:R9');
        expect(await screen.findByText('This spot is not in the data.')).toBeInTheDocument();
        await user.click(screen.getByRole('button', { name: 'Back to the first spot' }));
        expect(await screen.findByRole('grid')).toBeInTheDocument();
        expect(search()).toBe('?format=cash-6max-100bb');
    });

    it('flags a spot the solve rarely reaches', async () => {
        const rare = 'LJ:R2.5 HJ:R7.5';
        renderStudy(
            { [spotUrl(rare)]: spotBody({ ...VS_OPEN_SPOT, path: rare, actor: 'CO', reach: 0.00042 }) },
            `/study?format=cash-6max-100bb&path=${encodeURIComponent(rare)}`,
        );
        expect(await screen.findByText('Rarely reached')).toBeInTheDocument();
        expect(
            screen.getByText(
                'Played 0.042 % of the time: the solver barely trained this line, so its strategy is unreliable.',
            ),
        ).toBeInTheDocument();
    });

    it('says when the solve never reaches a spot', async () => {
        const never = 'LJ:R2.5 HJ:A';
        renderStudy(
            { [spotUrl(never)]: spotBody({ ...VS_OPEN_SPOT, path: never, actor: 'CO', reach: 0 }) },
            `/study?format=cash-6max-100bb&path=${encodeURIComponent(never)}`,
        );
        expect(await screen.findByText(/^Never reached when everyone plays the solved ranges/)).toBeInTheDocument();
    });

    it('flags nothing on a spot the solve reaches often', async () => {
        renderStudy();
        expect(await screen.findByRole('grid')).toBeInTheDocument();
        expect(screen.queryByText('Rarely reached')).not.toBeInTheDocument();
    });
});

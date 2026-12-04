import clsx from 'clsx';
import type { ReactNode } from 'react';
import { Icons, type Icon } from '@/Components/Icons';
import HeroActions from '@/Components/Trainer/HeroActions';
import Table from '@/Components/Trainer/Table';
import { useTrainerSession, type Stage } from '@/Hooks/useTrainerSession';
import MainLayout from '@/Layouts/MainLayout';
import PageLayout from '@/Layouts/PageLayout';
import type { Card } from '@/Poker/Cards';
import type { HandState } from '@/Poker/PreflopEngine';

/** No community cards are dealt yet (preflop only). */
const NO_BOARD: readonly Card[] = [];

const STAGES: readonly { stage: Stage; label: string; className: string }[] = [
    { stage: 'preflop', label: 'Preflop', className: 'rounded-r-none' },
    { stage: 'flop', label: 'Flop', className: 'rounded-l-none' },
];

function resultMessage(hand: HandState): string {
    switch (hand.result) {
        case 'hero_fold':
            return 'You folded.';
        case 'hero_call':
            return `You called ${hand.toCall}BB. Pot: ${hand.pot}BB`;
        case 'villain_fold':
            return 'Villain folded. You win!';
        case 'villain_call':
            return `Villain called. Pot: ${hand.pot}BB`;
        case null:
            return '';
    }
}

interface ControlButtonProps {
    icon: Icon;
    iconClassName: string;
    onClick: () => void;
    children: ReactNode;
}

const ControlButton = ({ icon: ButtonIcon, iconClassName, onClick, children }: ControlButtonProps) => (
    <button
        type="button"
        onClick={onClick}
        className="group flex items-center rounded-md bg-brand-100 px-4 py-1 font-bold text-neutral-100 transition-all hover:bg-brand-200 hover:text-neutral-100"
    >
        <ButtonIcon aria-hidden className={clsx('my-1 mr-2 size-[1em]', iconClassName)} />
        {children}
    </button>
);

const Train = () => {
    const session = useTrainerSession();
    const { hand, isTraining } = session;
    const InfoIcon = Icons.info;

    return (
        <MainLayout title="Trainer">
            <div className="flex w-full flex-col">
                <PageLayout>
                    <div className="mt-[10rem] flex flex-col items-center">
                        <Table
                            positions={session.positions}
                            loading={session.loading}
                            boardCards={NO_BOARD}
                            roles={session.roles}
                            isTraining={isTraining}
                            heroCards={hand?.heroHand ?? NO_BOARD}
                            rotationOffset={session.rotationOffset}
                            pot={hand?.pot}
                            lastVillainAction={session.lastVillainAction}
                            onSetRole={session.setRole}
                            onClearRole={session.clearRole}
                        />

                        <div className="mt-[6rem] flex flex-col items-center gap-6">
                            {!isTraining ? (
                                <>
                                    <div className="flex flex-col items-center gap-2">
                                        <div className="flex items-center gap-2 font-semibold text-neutral-600">
                                            <p className="text-xs">Starting spot</p>
                                            <InfoIcon aria-hidden className="size-[1em] text-xs" />
                                        </div>
                                        <div className="flex rounded-lg border border-neutral-400 bg-neutral-200">
                                            {STAGES.map(({ stage, label, className }) => (
                                                <button
                                                    key={stage}
                                                    type="button"
                                                    aria-pressed={session.stage === stage}
                                                    onClick={() => session.setStage(stage)}
                                                    className={clsx(
                                                        'rounded-md px-4 py-1 text-sm font-semibold transition-all',
                                                        className,
                                                        session.stage === stage
                                                            ? 'bg-brand-100 text-neutral-100 shadow-lg'
                                                            : 'text-gray-400 hover:text-gray-200',
                                                    )}
                                                >
                                                    {label}
                                                </button>
                                            ))}
                                        </div>
                                    </div>

                                    <ControlButton
                                        icon={Icons.play}
                                        iconClassName="fill-current text-2xl"
                                        onClick={session.start}
                                    >
                                        START
                                    </ControlButton>
                                </>
                            ) : (
                                <>
                                    {hand?.heroToAct && !hand.handOver && (
                                        <HeroActions toCall={hand.toCall} onAction={session.act} />
                                    )}

                                    {hand?.handOver && (
                                        <div className="flex flex-col items-center gap-3">
                                            <p className="text-sm font-semibold text-neutral-600">
                                                {resultMessage(hand)}
                                            </p>
                                            <ControlButton
                                                icon={Icons.refresh}
                                                iconClassName="text-xl"
                                                onClick={session.start}
                                            >
                                                NEXT HAND
                                            </ControlButton>
                                        </div>
                                    )}

                                    <ControlButton
                                        icon={Icons.stop}
                                        iconClassName="fill-current text-2xl"
                                        onClick={session.stop}
                                    >
                                        STOP
                                    </ControlButton>
                                </>
                            )}
                        </div>
                    </div>
                </PageLayout>
            </div>
        </MainLayout>
    );
};

export default Train;

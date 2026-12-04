import clsx from 'clsx';
import type { ReactNode } from 'react';
import SegmentedControl from '@/Components/Form/SegmentedControl';
import { Icons, type Icon } from '@/Components/Icons';
import HeroActions from '@/Components/Trainer/HeroActions';
import Table from '@/Components/Trainer/Table';
import { useTranslation, type Translate } from '@/Hooks/usePreferences';
import { useTrainerSession, type Stage } from '@/Hooks/useTrainerSession';
import { Page } from '@/Layouts/MainLayout';
import type { Card } from '@/Poker/Cards';
import type { HandState } from '@/Poker/PreflopEngine';

/** No community cards are dealt yet (preflop only). */
const NO_BOARD: readonly Card[] = [];

const STAGES: readonly Stage[] = ['preflop', 'flop'];

function resultMessage(t: Translate, hand: HandState): string {
    switch (hand.result) {
        case 'hero_fold':
            return t('trainer.results.heroFold');
        case 'hero_call':
            return t('trainer.results.heroCall', { amount: hand.toCall, pot: hand.pot });
        case 'villain_fold':
            return t('trainer.results.villainFold');
        case 'villain_call':
            return t('trainer.results.villainCall', { pot: hand.pot });
        case null:
            return '';
    }
}

interface ControlButtonProps {
    icon: Icon;
    iconClassName: string;
    onClick: () => void;
    disabled?: boolean;
    children: ReactNode;
}

const ControlButton = ({ icon: ButtonIcon, iconClassName, onClick, disabled, children }: ControlButtonProps) => (
    <button
        type="button"
        onClick={onClick}
        disabled={disabled}
        className="inline-flex min-h-11 items-center rounded-[0.65rem] bg-brand px-5 font-medium text-on-brand transition-colors not-disabled:hover:bg-brand-hover disabled:cursor-not-allowed disabled:opacity-50"
    >
        <ButtonIcon aria-hidden className={clsx('mr-2 size-[1em]', iconClassName)} />
        {children}
    </button>
);

const Train = () => {
    const session = useTrainerSession();
    const { t } = useTranslation();
    const { hand, isTraining } = session;
    const InfoIcon = Icons.info;

    return (
        <Page title={t('trainer.title')}>
            <div className="mt-20 flex flex-col items-center">
                <Table
                    positions={session.positions}
                    positionsLoad={session.positionsRequest}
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
                                <div className="flex items-center gap-2 font-medium text-fg-muted">
                                    <p className="text-xs">{t('trainer.startingSpot')}</p>
                                    <InfoIcon aria-hidden className="size-[1em] text-xs" />
                                </div>
                                <SegmentedControl<Stage>
                                    label={t('trainer.startingSpot')}
                                    value={session.stage}
                                    onChange={session.setStage}
                                    segments={STAGES.map((stage) => ({
                                        value: stage,
                                        label: t(`trainer.stages.${stage}`),
                                    }))}
                                />
                            </div>

                            <ControlButton
                                icon={Icons.play}
                                iconClassName="fill-current text-2xl"
                                onClick={session.start}
                                disabled={session.positionsRequest.status !== 'ready'}
                            >
                                {t('trainer.start')}
                            </ControlButton>
                        </>
                    ) : (
                        <>
                            {hand?.heroToAct && !hand.handOver && (
                                <HeroActions toCall={hand.toCall} onAction={session.act} />
                            )}

                            {hand?.handOver && (
                                <div className="flex flex-col items-center gap-3">
                                    <p className="text-sm font-medium text-fg-muted">{resultMessage(t, hand)}</p>
                                    <ControlButton icon={Icons.refresh} iconClassName="text-xl" onClick={session.start}>
                                        {t('trainer.nextHand')}
                                    </ControlButton>
                                </div>
                            )}

                            <ControlButton
                                icon={Icons.stop}
                                iconClassName="fill-current text-2xl"
                                onClick={session.stop}
                            >
                                {t('trainer.stop')}
                            </ControlButton>
                        </>
                    )}
                </div>
            </div>
        </Page>
    );
};

export default Train;

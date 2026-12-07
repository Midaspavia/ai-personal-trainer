package ch.zhaw.it.pm3.aipersonaltrainer.strategy;

import ch.zhaw.it.pm3.aipersonaltrainer.model.StrategyResult;
import ch.zhaw.it.pm3.aipersonaltrainer.model.PoseFrame;

public interface Strategy {
    StrategyResult evaluate(PoseFrame frame);
}

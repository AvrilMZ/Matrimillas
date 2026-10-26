package ar.uba.fi.ingsoft1.product_example.services;

import ar.uba.fi.ingsoft1.product_example.common.exception.MissingPermissionsException;
import ar.uba.fi.ingsoft1.product_example.common.exception.NoSuchEntityException;
import ar.uba.fi.ingsoft1.product_example.schemas.bonus.rules.BonusRuleDTO;
import ar.uba.fi.ingsoft1.product_example.schemas.bonus.rules.CreateBonusRuleRequest;
import java.util.List;

public interface BonusRuleService {
    List<BonusRuleDTO> getBonusRules(long groupId, Long userId)
            throws NoSuchEntityException, MissingPermissionsException;

    BonusRuleDTO createBonusRule(long groupId, CreateBonusRuleRequest dto, Long userId)
            throws Exception, NoSuchEntityException, MissingPermissionsException;

    void deleteBonusRule(long groupId, long ruleId, Long userId)
            throws NoSuchEntityException, MissingPermissionsException;
}

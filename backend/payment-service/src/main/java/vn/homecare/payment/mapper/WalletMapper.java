package vn.homecare.payment.mapper;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import vn.homecare.payment.dto.response.BankAccountResponse;
import vn.homecare.payment.dto.response.EarningLineResponse;
import vn.homecare.payment.dto.response.WalletResponse;
import vn.homecare.payment.entity.BankAccount;
import vn.homecare.payment.entity.EarningLine;
import vn.homecare.payment.entity.Wallet;

@Mapper
public interface WalletMapper {

    @Mapping(target = "ownerType", expression = "java(wallet.getOwnerType().name())")
    WalletResponse toResponse(Wallet wallet);

    @Mapping(target = "status", expression = "java(line.getStatus().name())")
    EarningLineResponse toEarningLine(EarningLine line);

    @Mapping(target = "ownerType", expression = "java(account.getOwnerType().name())")
    @Mapping(target = "maskedAccountNumber", expression = "java(\"****\" + account.getAccountLast4())")
    BankAccountResponse toBankAccount(BankAccount account);
}

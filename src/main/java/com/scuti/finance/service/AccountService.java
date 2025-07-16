package com.scuti.finance.service;

import com.scuti.finance.dto.AccountRequest;
import com.scuti.finance.dto.AccountResponse;
import com.scuti.finance.entity.Account;
import com.scuti.finance.entity.User;
import com.scuti.finance.exception.BusinessException;
import com.scuti.finance.repository.AccountRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AccountService {

    private final AccountRepository accountRepository;
    private final UserService userService;

    @Transactional
    public AccountResponse createAccount(AccountRequest request) {
        User currentUser = userService.getCurrentUser();

        Account account = Account.builder()
                .name(request.getName())
                .balance(request.getBalance())
                .description(request.getDescription())
                .type(request.getType())
                .user(currentUser)
                .build();

        Account savedAccount = accountRepository.save(account);
        return mapToAccountResponse(savedAccount);
    }

    @Transactional(readOnly = true)
    public List<AccountResponse> getCurrentUserAccounts() {
        User currentUser = userService.getCurrentUser();
        return accountRepository.findByUserId(currentUser.getId())
                .stream()
                .map(this::mapToAccountResponse)
                .collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public AccountResponse getAccountById(UUID accountId) {
        User currentUser = userService.getCurrentUser();
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new BusinessException("Account not found"));

        // Ensure the account belongs to the current user
        if (!account.getUser().getId().equals(currentUser.getId())) {
            throw new BusinessException("Access denied");
        }

        return mapToAccountResponse(account);
    }

    @Transactional
    public AccountResponse updateAccount(UUID accountId, AccountRequest request) {
        User currentUser = userService.getCurrentUser();
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new BusinessException("Account not found"));

        // Ensure the account belongs to the current user
        if (!account.getUser().getId().equals(currentUser.getId())) {
            throw new BusinessException("Access denied");
        }

        account.setName(request.getName());
        account.setBalance(request.getBalance());
        account.setDescription(request.getDescription());
        account.setType(request.getType());

        Account updatedAccount = accountRepository.save(account);
        return mapToAccountResponse(updatedAccount);
    }

    @Transactional
    public void deleteAccount(UUID accountId) {
        User currentUser = userService.getCurrentUser();
        Account account = accountRepository.findById(accountId)
                .orElseThrow(() -> new BusinessException("Account not found"));

        // Ensure the account belongs to the current user
        if (!account.getUser().getId().equals(currentUser.getId())) {
            throw new BusinessException("Access denied");
        }

        accountRepository.delete(account);
    }

    private AccountResponse mapToAccountResponse(Account account) {
        return AccountResponse.builder()
                .id(account.getId())
                .name(account.getName())
                .balance(account.getBalance())
                .description(account.getDescription())
                .type(account.getType())
                .createdAt(account.getCreatedAt())
                .build();
    }
}

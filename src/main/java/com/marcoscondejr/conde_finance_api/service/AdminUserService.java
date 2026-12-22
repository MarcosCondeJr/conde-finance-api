package com.marcoscondejr.conde_finance_api.service;

import com.marcoscondejr.conde_finance_api.dto.user.UserResponseDTO;
import com.marcoscondejr.conde_finance_api.entity.User;
import com.marcoscondejr.conde_finance_api.enums.UserStatus;
import com.marcoscondejr.conde_finance_api.event.UserStatusChangedEvent;
import com.marcoscondejr.conde_finance_api.exception.BusinessException;
import com.marcoscondejr.conde_finance_api.exception.ObjectNotFoundException;
import com.marcoscondejr.conde_finance_api.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Objects;
import java.util.Set;

/**
 * Aprovação e bloqueio de usuários. O acesso a /api/admin já é restrito a ROLE_ADMIN
 */
@Service
@Transactional(readOnly = true)
public class AdminUserService extends BaseService {

    @Autowired
    private UserRepository repository;

    @Autowired
    private ApplicationEventPublisher eventPublisher;

    public Page<UserResponseDTO> getUsers(UserStatus status, Pageable pageable) {
        Page<User> users = status == null
                ? this.repository.findAll(pageable)
                : this.repository.findAllByStatus(status, pageable);

        return users.map(UserResponseDTO::fromEntity);
    }

    public long countPending() {
        return this.repository.countByStatus(UserStatus.PENDING);
    }

    @Transactional
    public UserResponseDTO approve(Long id) {
        return this.changeStatus(id, Set.of(UserStatus.PENDING, UserStatus.REJECTED), UserStatus.ACTIVE,
                "Só é possível aprovar cadastros pendentes ou recusados.");
    }

    @Transactional
    public UserResponseDTO reject(Long id) {
        return this.changeStatus(id, Set.of(UserStatus.PENDING), UserStatus.REJECTED,
                "Só é possível recusar cadastros pendentes.");
    }

    @Transactional
    public UserResponseDTO block(Long id) {
        if (Objects.equals(id, this.getCurrentUserId())) {
            throw new BusinessException("Você não pode bloquear o próprio usuário.");
        }

        return this.changeStatus(id, Set.of(UserStatus.ACTIVE), UserStatus.BLOCKED,
                "Só é possível bloquear usuários ativos.");
    }

    @Transactional
    public UserResponseDTO reactivate(Long id) {
        return this.changeStatus(id, Set.of(UserStatus.BLOCKED), UserStatus.ACTIVE,
                "Só é possível reativar usuários bloqueados.");
    }

    private UserResponseDTO changeStatus(Long id, Set<UserStatus> allowedFrom, UserStatus target, String error) {
        User user = this.repository.findById(id)
                .orElseThrow(() -> new ObjectNotFoundException("Usuário não encontrado"));

        if (!allowedFrom.contains(user.getStatus())) {
            throw new BusinessException(error);
        }

        UserStatus from = user.getStatus();
        user.setStatus(target);
        User saved = this.repository.save(user);

        this.eventPublisher.publishEvent(new UserStatusChangedEvent(saved.getId(), from, target));
        return UserResponseDTO.fromEntity(saved);
    }
}

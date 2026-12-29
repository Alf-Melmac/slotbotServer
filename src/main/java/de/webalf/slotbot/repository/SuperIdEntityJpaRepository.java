package de.webalf.slotbot.repository;

import de.webalf.slotbot.model.AbstractSuperIdEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.repository.NoRepositoryBean;

/**
 * @author Alf
 * @since 02.08.2021
 */
@NoRepositoryBean
public interface SuperIdEntityJpaRepository<T extends AbstractSuperIdEntity> extends JpaRepository<T, Long>, JpaSpecificationExecutor<T> {
}

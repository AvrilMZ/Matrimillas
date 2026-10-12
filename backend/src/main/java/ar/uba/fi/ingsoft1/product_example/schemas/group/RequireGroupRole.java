package ar.uba.fi.ingsoft1.product_example.schemas.group;

import static java.lang.annotation.ElementType.METHOD;
import static java.lang.annotation.RetentionPolicy.RUNTIME;

import ar.uba.fi.ingsoft1.product_example.model.group.GroupRole;
import java.lang.annotation.Retention;
import java.lang.annotation.Target;
import org.springframework.security.access.prepost.PreAuthorize;

@Target(METHOD)
@Retention(RUNTIME)
@PreAuthorize(
        """
    @groupService.groupMemberHasRole(
        {groupId},
        authentication.getName(),
        T(ar.uba.fi.ingsoft1.product_example.model.group.GroupRole).valueOf('{role}')
    )
    """)
public @interface RequireGroupRole {
    String groupId();

    GroupRole role();
}

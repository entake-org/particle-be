package io.entake.particle.audit.service.impl;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.List;

import io.entake.particle.audit.model.AuditEventDTO;
import io.entake.particle.audit.service.AuditLogService;
import io.entake.particle.audit.service.AuditLogWriterService;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.reflect.FieldUtils;
import org.apache.commons.lang3.reflect.MethodUtils;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class AuditLogServiceImpl implements AuditLogService {

	private static final String FIELD_NAME = "identifier";
	private static final String METHOD_NAME = "getIdentifier";

    private final AuditLogWriterService auditLogWriterService;

	public AuditLogServiceImpl(AuditLogWriterService auditLogWriterService) {
		this.auditLogWriterService = auditLogWriterService;
	}

	public void generateLogs(Object o, String eventType, String app, String function) {
		List<AuditEventDTO> events = getEvents(o, eventType, app, function);
		if (!events.isEmpty()) {
			this.auditLogWriterService.writeAuditLogs(events);
		}
	}

	/**
	 * This method inspects the response object, gathers the user information and produces either a single event or a
	 * list of events, assuming a list of transactions or individuals were returned via an endpoint.
	 */
	private List<AuditEventDTO> getEvents(Object o, String eventType, String app, String function) {
		List<AuditEventDTO> events = new ArrayList<>();
		Authentication user = SecurityContextHolder.getContext().getAuthentication();

		if (o instanceof Collection<?>) {
			for (Object obj : (Collection<?>) o) {
				AuditEventDTO event = extractEventDTO(obj, eventType, app, function, user);
				if (event != null) {
					events.add(event);
				}
			}
		} else {
			AuditEventDTO event = extractEventDTO(o, eventType, app, function, user);
			if (event != null) {
				events.add(event);
			}
		}

		return events;
	}

	/**
	 * This method will produce the event object and will make the necessary call to extract the identifier from the
	 * endpoint's response.
	 */
	private AuditEventDTO extractEventDTO(Object o, String eventType, String app, String function, Authentication user) {
		String identifier = extractIdentifier(o);
		if (identifier == null) {
			return null;
		}

		AuditEventDTO dto = new AuditEventDTO();
		dto.setApp(app);
		dto.setIdentifier(identifier);
		dto.setFunction(function);
		dto.setTimestamp(new Date());
		dto.setType(eventType);
		if (user != null) {
			Object principal = user.getPrincipal();
			dto.setUserName(principal == null ? null : principal.toString());
			dto.setRoles(user.getAuthorities() == null
					? List.of()
					: user.getAuthorities().stream().map(GrantedAuthority::getAuthority).toList());
		} else {
			dto.setRoles(List.of());
		}

		return dto;
	}

	/**
	 * This delegating method will first attempt to gather the identifier from a field on the object "identifier" and
	 * will only attempt to gather the data from the "getIdentifier()" method if it is unable to find it off a simple
	 * field.
	 */
	private String extractIdentifier(Object o) {
		if (o == null) {
			return null;
		}

		String returnValue = extractIdentifierFromField(o);
		returnValue = returnValue != null ? returnValue : extractIdentifierFromMethod(o);

		return returnValue;
	}

	/**
	 * Uses reflection to extract the identifier from a field of the same name.
	 */
	private String extractIdentifierFromField(Object o) {
		try {
			Field field = FieldUtils.getField(o.getClass(), FIELD_NAME, true);
			if (field == null) {
				log.trace("Identifier Field Doesn't Exist");
				return null;
			}

			field.setAccessible(true);

			Object returnValue = field.get(o);

			if (returnValue != null) {
				return returnValue.toString();
			}
		} catch (SecurityException e) {
			log.trace("No Access to Field", e);
		} catch (IllegalArgumentException e) {
			log.trace("Bad Argument to Retrieve Field", e);
		} catch (IllegalAccessException e) {
			log.trace("Illegal Access to Field", e);
		}

		return null;
	}

	/**
	 * Uses reflection to gather the identifier from a getIdentifier() method on the class.
	 */
	private String extractIdentifierFromMethod(Object o) {
		try {
			Method method = MethodUtils.getMatchingMethod(o.getClass(), METHOD_NAME);
			if (method == null) {
				log.trace("Identifier Method Doesn't Exist");
				return null;
			}

			method.setAccessible(true);

			Object returnValue = method.invoke(o);

			if (returnValue != null) {
				return returnValue.toString();
			}
		} catch (IllegalAccessException e) {
			log.debug("Illegal Access to Method", e);
		} catch (InvocationTargetException e) {
			log.debug("Failed to Invoke Method", e);
		} catch (SecurityException e) {
			log.debug("No Access to Method", e);
		}

		return null;
	}


}

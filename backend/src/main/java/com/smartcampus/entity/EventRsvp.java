package com.smartcampus.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "event_rsvps", uniqueConstraints = @UniqueConstraint(columnNames = {"event_id", "user_id"}))
public class EventRsvp {

    public enum RsvpStatus {
        GOING, INTERESTED
    }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "event_id")
    private CampusEvent event;

    @ManyToOne(optional = false)
    @JoinColumn(name = "user_id")
    private User user;

    @Enumerated(EnumType.STRING)
    private RsvpStatus status = RsvpStatus.GOING;

    public EventRsvp() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public CampusEvent getEvent() { return event; }
    public void setEvent(CampusEvent event) { this.event = event; }
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
    public RsvpStatus getStatus() { return status; }
    public void setStatus(RsvpStatus status) { this.status = status; }
}
